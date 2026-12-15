package com.starsail.modules.theme.service.impl;

import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.theme.service.ThemeAssetService;
import com.starsail.modules.theme.vo.ThemeAssetCheckVO;
import com.starsail.modules.theme.vo.ThemeAssetVO;
import com.starsail.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * 【实现类】主题背景素材：归档 + 备份 + 体检。
 *
 * 目录约定（都在 blog.storage.local-dir 即 upload/ 下）：
 *   正式文件：theme/{image|video}/{yyyy}/{MM}/{uuid}.{ext}   → URL /static/theme/...
 *   备份副本：theme-backup/theme/{image|video}/{yyyy}/{MM}/{uuid}.{ext}
 *
 * 为什么备份路径要照抄相对路径而不是另起名字：
 *   URL → 文件 的映射只靠字符串替换，不用字典也不用数据库，
 *   主文件丢了直接把 backup 复制回主路径就能恢复，索引和存储永远对得上。
 *
 * 为什么校验文件头而不是只看扩展名：
 *   实测遇到过 .png 实际是 WebP 的文件。只看扩展名会"校验通过"，
 *   但浏览器/静态服务器可能按错误 MIME 返回。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThemeAssetServiceImpl implements ThemeAssetService {

    private static final String THEME_DIR = "theme";
    private static final String BACKUP_DIR = "theme-backup";
    private static final String URL_PREFIX = "/static/";
    private static final long MB = 1024L * 1024L;

    private static final Set<String> IMAGE_TYPES = Set.of("jpg", "png", "gif", "webp", "avif");   // 不含 svg：同源脚本风险
    private static final Set<String> VIDEO_TYPES = Set.of("mp4", "mov", "webm", "ogg", "avi");

    private final StorageService storageService;

    @Value("${blog.storage.local-dir}")
    private String localDir;

    @Value("${blog.upload.image-max-mb:20}")
    private long imageMaxMb;

    @Value("${blog.upload.video-max-mb:200}")
    private long videoMaxMb;

    // ==================== 写入 ====================

    @Override
    public ThemeAssetVO store(MultipartFile file, String kind) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择要上传的文件");
        }
        if (!"image".equals(kind) && !"video".equals(kind)) {
            throw new BizException(ResultCode.PARAM_ERROR, "kind 只能是 image 或 video");
        }

        // ① 嗅探真实类型（不看扩展名）
        String type = sniffMultipart(file);
        if (type == null) {
            throw new BizException(ResultCode.PARAM_ERROR,
                    "无法识别的文件内容。支持图片 jpg/png/webp/gif/avif、视频 mp4/webm/ogg");
        }
        boolean isVideo = VIDEO_TYPES.contains(type);
        if ("video".equals(kind) != isVideo) {
            throw new BizException(ResultCode.PARAM_ERROR,
                    isVideo ? "这是视频文件，请切换为「视频壁纸」后上传" : "这是图片文件，请切换为「图片壁纸」后上传");
        }

        long maxMb = isVideo ? videoMaxMb : imageMaxMb;
        if (file.getSize() > maxMb * MB) {
            throw new BizException(ResultCode.FILE_TOO_LARGE, "文件不能超过 " + maxMb + "MB");
        }

        // ② 存到专用目录 theme/{kind}/yyyy/MM/，扩展名按真实类型纠偏（.png 实为 WebP 时存成 .webp）
        StorageService.StoredFile stored = storageService.store(file, THEME_DIR + "/" + kind, type);

        // ③ 同步写一份备份：同相对路径镜像到 theme-backup/
        Path main = resolve(stored.path());
        Path backup = resolve(BACKUP_DIR + "/" + stored.path());
        boolean backedUp = false;
        try {
            Files.createDirectories(backup.getParent());
            Files.copy(main, backup, StandardCopyOption.REPLACE_EXISTING);
            backedUp = true;
        } catch (IOException e) {
            log.error("背景素材备份失败: {} -> {}", main, backup, e);
        }

        // ④ 写完立刻回读校验，别等用户刷新页面才发现坏文件
        String bad = probe(main);
        if (bad != null) {
            throw new BizException(ResultCode.SERVER_ERROR, "素材写入后校验失败：" + bad);
        }

        ThemeAssetVO vo = new ThemeAssetVO();
        vo.setUrl(stored.url());
        vo.setPath(stored.path());
        vo.setBackupPath(backedUp ? BACKUP_DIR + "/" + stored.path() : null);
        vo.setSize(stored.size());
        vo.setName(file.getOriginalFilename());
        vo.setExt(type);
        vo.setSha256(stored.sha256());
        vo.setValid(true);
        log.info("背景素材已归档: {} ({}KB, 备份={})", stored.path(), stored.size() / 1024, backedUp);
        return vo;
    }

    // ==================== 体检 ====================

    @Override
    public ThemeAssetCheckVO verify(List<String> urls) {
        ThemeAssetCheckVO vo = new ThemeAssetCheckVO();
        if (urls != null) {
            for (String url : urls) {
                if (url == null || url.isBlank()) continue;
                vo.getItems().add(verifyOne(url));
            }
        }

        int ok = 0, restored = 0, backedUp = 0, lost = 0;
        for (ThemeAssetCheckVO.Item it : vo.getItems()) {
            if (it.isValid()) ok++;
            if (it.isRestored()) restored++;
            if (it.isBackedUp()) backedUp++;
            if (it.isLost()) lost++;
        }
        vo.setTotal(vo.getItems().size());
        vo.setOk(ok);
        vo.setRestored(restored);
        vo.setBackedUp(backedUp);
        vo.setLost(lost);

        if (vo.getTotal() == 0) {
            vo.setSummary("未配置背景素材");
        } else if (lost == 0) {
            vo.setSummary(restored > 0
                    ? "素材 " + ok + "/" + vo.getTotal() + " 可用，其中 " + restored + " 个已从备份自动恢复"
                    : "素材 " + ok + "/" + vo.getTotal() + " 全部正常，备份完整");
        } else {
            vo.setSummary(lost + " 个素材丢失且无备份，请重新上传");
        }
        return vo;
    }

    private ThemeAssetCheckVO.Item verifyOne(String url) {
        ThemeAssetCheckVO.Item it = new ThemeAssetCheckVO.Item();
        it.setUrl(url);

        // 只有真正的外部地址才跳过本地校验；其它不以 /static/ 开头的（比如被写坏的 Windows 路径）
        // 一律判为非法 —— 否则坏配置会被当作"外链正常"悄悄放行
        boolean external = url.startsWith("http://") || url.startsWith("https://") || url.startsWith("data:");
        if (external) {
            it.setExternal(true);
            it.setValid(true);
            it.setReason("外部链接，跳过本地校验");
            return it;
        }
        if (!url.startsWith(URL_PREFIX)) {
            it.setLost(true);
            it.setReason("地址不合法（应以 /static/ 开头或为 http(s) 链接）");
            return it;
        }

        String relative = url.substring(URL_PREFIX.length());
        int q = relative.indexOf('?');
        if (q >= 0) relative = relative.substring(0, q);

        Path main;
        Path backup;
        try {
            main = resolve(relative);
            backup = resolve(BACKUP_DIR + "/" + relative);
        } catch (Exception e) {
            it.setLost(true);
            it.setReason("非法路径");
            return it;
        }
        it.setFile(relative);
        it.setBackup(BACKUP_DIR + "/" + relative);

        String mainBad = probe(main);
        String backupBad = probe(backup);

        // 主文件坏了但备份完好 → 自动恢复（这是"备份效果"真正兑现的地方）
        if (mainBad != null && backupBad == null) {
            String cause = mainBad;
            try {
                Files.createDirectories(main.getParent());
                Files.copy(backup, main, StandardCopyOption.REPLACE_EXISTING);
                mainBad = probe(main);
                if (mainBad == null) {
                    it.setRestored(true);
                    log.warn("背景素材主文件异常({})，已从备份恢复: {}", cause, relative);
                }
            } catch (IOException e) {
                log.error("从备份恢复失败: {}", relative, e);
            }
        }

        // 主文件正常但备份缺 → 顺手补备份（旧数据、手工拷贝的文件靠这一步纳入保护）
        boolean backupOk = backupBad == null;
        if (mainBad == null && !backupOk) {
            try {
                Files.createDirectories(backup.getParent());
                Files.copy(main, backup, StandardCopyOption.REPLACE_EXISTING);
                backupOk = true;
                it.setBackedUp(true);
            } catch (IOException e) {
                log.warn("补写备份失败: {}", relative, e);
            }
        }

        it.setBackupExists(backupOk);
        it.setExists(Files.exists(main));
        it.setReadable(Files.isReadable(main));
        try {
            if (Files.exists(main)) it.setSize(Files.size(main));
        } catch (IOException ignored) {
            // 大小读不到不影响结论
        }
        it.setValid(mainBad == null);
        it.setLost(mainBad != null);
        it.setReason(mainBad);
        return it;
    }

    /**
     * 探测一个文件是否可用。返回 null = 正常；否则返回人类可读的原因。
     * 四道关：存在 → 普通文件 → 非空可读 → 文件头内容可识别。
     */
    private String probe(Path p) {
        try {
            if (!Files.exists(p)) return "文件不存在";
            if (!Files.isRegularFile(p)) return "不是普通文件";
            if (!Files.isReadable(p)) return "文件不可读";
            if (Files.size(p) <= 0) return "文件为空";
            if (sniffHead(readHead(p)) == null) return "文件内容无法识别，可能已损坏";
            return null;
        } catch (IOException e) {
            return "读取失败：" + e.getMessage();
        }
    }

    // ==================== 类型嗅探 ====================

    private String sniffMultipart(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return sniffHead(readHead(in));
        } catch (IOException e) {
            return null;
        }
    }

    private String sniffHead(byte[] h) {
        if (h == null || h.length < 4) return null;

        // JPEG: FF D8 FF
        if ((h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return "jpg";
        // PNG: 89 50 4E 47
        if ((h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') return "png";
        // GIF: GIF8
        if (h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8') return "gif";
        // OGG: OggS
        if (h[0] == 'O' && h[1] == 'g' && h[2] == 'g' && h[3] == 'S') return "ogg";
        // WebM / Matroska: 1A 45 DF A3
        if ((h[0] & 0xFF) == 0x1A && (h[1] & 0xFF) == 0x45 && (h[2] & 0xFF) == 0xDF && (h[3] & 0xFF) == 0xA3) return "webm";

        // RIFF 容器：WEBP / AVI
        if (h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F') {
            if (h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') return "webp";
            if (h[8] == 'A' && h[9] == 'V' && h[10] == 'I') return "avi";
        }

        // ISO BMFF（MP4 / MOV / AVIF）：第 4-7 字节为 "ftyp"
        if (h.length >= 12 && h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p') {
            String brand = new String(h, 8, 4, StandardCharsets.ISO_8859_1);
            if (brand.startsWith("avif") || brand.startsWith("avis") || brand.startsWith("heic") || brand.startsWith("mif1")) {
                return "avif";
            }
            if (brand.startsWith("qt")) return "mov";
            return "mp4";
        }

        return null;
    }

    private byte[] readHead(Path p) throws IOException {
        try (InputStream in = Files.newInputStream(p)) {
            return readHead(in);
        }
    }

    private byte[] readHead(InputStream in) throws IOException {
        byte[] buf = new byte[512];
        int n = in.read(buf);
        if (n <= 0) return new byte[0];
        return n == buf.length ? buf : Arrays.copyOf(buf, n);
    }

    // ==================== 路径 ====================

    /** 相对路径 → 绝对路径，并保证不越出 upload 根目录（防路径穿越） */
    private Path resolve(String relative) {
        Path base = Paths.get(localDir).toAbsolutePath().normalize();
        Path target = base.resolve(relative).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("非法路径: " + relative);
        }
        return target;
    }
}
