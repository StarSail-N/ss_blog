package com.starsail.modules.theme.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 【实体类】全局主题配置 —— 对应 theme_config 表（只有一行）。
 * glassJson / backgroundJson 直接存 JSON 字符串，前端读后解析成对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("theme_config")
public class ThemeConfig extends BaseEntity {
    private String mode;            // light / dark / system
    private String brandColor;      // 品牌色，如 #4F46E5
    private String glassJson;       // 毛玻璃配置（预设/透明度/模糊度/作用范围）
    private String backgroundJson;  // 背景配置（图片/视频/壁纸/遮罩等）
    /** 页脚配置：{"divider": 0-100}，页脚顶部分隔线透明度，0 = 不显示 */
    private String footerJson;
}
