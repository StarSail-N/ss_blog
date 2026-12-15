package com.starsail.modules.resource.vo;

import lombok.Data;
import java.time.LocalDateTime;

/** 【VO】资源卡片展示对象（含文件大小、下载量，前台要显示）。 */
@Data
public class ResourceVO {
    private Long id;
    private String name;
    private String description;
    private Long categoryId;
    private String ext;
    private Long size;
    private String url;
    private String thumbPath;
    private Long downloadCount;
    private LocalDateTime createTime;
}
