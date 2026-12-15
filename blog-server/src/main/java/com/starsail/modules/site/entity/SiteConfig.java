package com.starsail.modules.site.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 【实体类】站点配置 —— 对应 site_config 表（业务上只有一行）。
 *
 * 和 site_content 的分工：
 *   site_content  存"文案"，可以有很多条，按页面分块；
 *   site_config   存"设置"，字段固定（SEO、备案号、功能开关），一行搞定。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("site_config")
public class SiteConfig extends BaseEntity {
    private String siteName;
    private String siteSlogan;
    private String siteUrl;
    private String contactEmail;
    private String icp;              // 备案号
    private String seoKeywords;
    private String seoDescription;
    private String favicon;
    /** JSON 字符串：{"statsEnabled":true,"maintenance":false} */
    private String featureFlags;
}
