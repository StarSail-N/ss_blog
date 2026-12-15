package com.starsail.modules.theme.service;

import com.starsail.modules.theme.vo.ThemeAssetCheckVO;
import com.starsail.modules.theme.vo.ThemeAssetVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 【Service】主题背景素材：专用归档 + 备份 + 体检。
 *
 * 解决的问题：背景素材是"配置里长期引用、页面随时读取"的资源，
 * 以前和普通上传混在 wallpaper/ 与 video/ 两个目录里，一旦文件被误删、
 * 磁盘出问题或路径拼错，用户只看到背景消失且无从排查。
 *
 * 做法：
 * - 统一归档到 upload/theme/{image|video}/yyyy/MM/ 一个目录下
 * - 每份素材在 upload/theme-backup/ 下保留同相对路径的副本
 * - 体检 probe：存在 / 非空 / 可读 / 文件头魔数匹配（不信扩展名）
 * - 主文件丢了从备份恢复；主文件在、备份缺则补备份
 */
public interface ThemeAssetService {

    /** 保存背景素材（kind = image / video），返回归档信息并同步写备份 */
    ThemeAssetVO store(MultipartFile file, String kind);

    /** 体检一组 URL：逐项校验 + 自动恢复/补备份 */
    ThemeAssetCheckVO verify(List<String> urls);

    /**
     * 从主题配置的 background Map 里收集所有素材 URL。
     * 放在接口里做静态工具：Controller、启动自检、保存校验三处都要用同一套收集规则。
     */
    static List<String> urlsOf(Map<String, Object> background) {
        if (background == null) {
            return List.of();
        }
        Set<String> urls = new LinkedHashSet<>();
        Object current = background.get("url");
        if (current instanceof String s && !s.isBlank()) {
            urls.add(s);
        }
        Object list = background.get("urls");
        if (list instanceof Collection<?> c) {
            for (Object o : c) {
                if (o instanceof String s && !s.isBlank()) {
                    urls.add(s);
                }
            }
        }
        return new ArrayList<>(urls);
    }
}
