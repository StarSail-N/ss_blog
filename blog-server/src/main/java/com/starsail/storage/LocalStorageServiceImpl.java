package com.starsail.storage;

import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.UUID;

/**
 * 【实现类】本地磁盘存储 —— StorageService 的默认实现。
 * 目录规则：{local-dir}/{category}/{yyyy}/{MM}/{uuid}.{ext}
 * 边写文件边算 SHA-256，避免二次读盘。
 */
@Slf4j
@Service
public class LocalStorageServiceImpl implements StorageService {

    @Value("${blog.storage.local-dir}")
    private String localDir;

    @Value("${blog.storage.public-prefix}")
    private String publicPrefix;

    @Override
    public StoredFile store(MultipartFile file, String category) {
        return store(file, category, extractExt(file.getOriginalFilename()));
    }

    @Override
    public StoredFile store(MultipartFile file, String category, String extOverride) {
        String ext = (extOverride == null || extOverride.isBlank())
                ? extractExt(file.getOriginalFilename())
                : extOverride.toLowerCase();
        // 扩展名兜底校验：Controller 已校验白名单，但 StorageService 可能被别的调用方直接复用；
        // 扩展名若带 / 或 .. 会拼出穿越路径（外层必须 normalize + startsWith 双保险）
        if (!ext.matches("[a-z0-9]{1,8}")) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件扩展名不合法");
        }
        String safeCategory = category == null ? "misc" : category.replaceAll("[^a-zA-Z0-9_-]", "");
        if (safeCategory.isEmpty()) safeCategory = "misc";
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relative = safeCategory + "/" + datePath + "/" + filename;
        Path base = Paths.get(localDir).toAbsolutePath().normalize();
        Path target = base.resolve(relative).normalize();
        if (!target.startsWith(base)) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法的存储路径");
        }

        try {
            Files.createDirectories(target.getParent());
            String hash = copyAndDigest(file, target);
            return new StoredFile(relative, getUrl(relative), file.getSize(), hash);
        } catch (IOException e) {
            log.error("文件保存失败: {}", relative, e);
            throw new BizException(ResultCode.SERVER_ERROR, "文件保存失败，请重试");
        }
    }

    @Override
    public void delete(String path) {
        if (path == null || path.isBlank()) return;
        try {
            Path base = Paths.get(localDir).toAbsolutePath().normalize();
            Path target = base.resolve(path).normalize();
            // 防路径穿越：目标必须在 base 目录内
            if (!target.startsWith(base)) return;
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("删除文件失败: {}", path, e);
        }
    }

    @Override
    public String getUrl(String path) {
        return publicPrefix + "/" + path;
    }

    /** 边写边算哈希，一次 IO 完成两件事 */
    private String copyAndDigest(MultipartFile file, Path target) throws IOException {
        try (InputStream in = file.getInputStream();
             var out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) {
                out.write(buf, 0, len);
                digest.update(buf, 0, len);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 不可用", e);
        }
    }

    private String extractExt(String filename) {
        if (filename == null || !filename.contains(".")) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件名不合法");
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
