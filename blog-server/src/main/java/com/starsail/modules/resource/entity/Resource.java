package com.starsail.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 【实体类】资源文件 —— 对应 resource 表，记录上传的 PDF/图片/模板等。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("resource")
public class Resource extends BaseEntity {
    private String name;           // 展示名
    private String description;
    private Long categoryId;
    private String path;           // 相对存储路径 upload/2026/12/xxx.pdf
    private String originalName;   // 原始文件名（下载时用）
    private String ext;            // 扩展名
    private String mimeType;
    private Long size;             // 字节数，前台显示文件大小
    private String thumbPath;      // 缩略图路径
    private String hash;           // SHA-256，用于秒传去重
    private Long downloadCount;    // 下载次数
}
