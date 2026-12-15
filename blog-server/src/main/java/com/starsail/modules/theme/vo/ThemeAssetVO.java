package com.starsail.modules.theme.vo;

import lombok.Data;

/**
 * 【VO】主题背景素材上传结果。
 *
 * 比通用 UploadVO 多了备份路径、SHA-256 与有效性：
 * 主题背景是"配置里长期引用的资源"，一旦文件丢了页面就缺背景，
 * 所以它必须和普通上传（头像、封面）待遇不同 —— 有备份、有校验。
 */
@Data
public class ThemeAssetVO {
    /** 可访问地址：/static/theme/image/2026/12/xxx.jpg */
    private String url;
    /** 相对存储路径：theme/image/2026/12/xxx.jpg */
    private String path;
    /** 备份相对路径：theme-backup/theme/image/2026/12/xxx.jpg */
    private String backupPath;
    private long size;
    private String name;
    /** 按文件头纠偏后的真实扩展名 */
    private String ext;
    private String sha256;
    /** 回读校验是否通过 */
    private boolean valid;
}
