package com.starsail.modules.site.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 【实体类】站点内容分块 —— 前台每个页面可编辑的文案都存在这里。
 * 用「页编码 + 块键」定位一段文字，比如 page_code='home'、block_key='bio'。
 * 好处：改一段文字不用改代码，后台保存即对前台生效。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("site_content")
public class SiteContent extends BaseEntity {
    private String pageCode;    // 页编码：global/home/articles/resources/categories/about
    private String blockKey;    // 字段标识：site_name / page_title / bio ...
    private String blockValue;  // 实际文字内容
}
