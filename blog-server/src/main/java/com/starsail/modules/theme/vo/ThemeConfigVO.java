package com.starsail.modules.theme.vo;

import lombok.Data;
import java.util.Map;

/** 【VO】返回给前端的主题配置：JSON 字段解析成 Map，前端直接读属性。 */
@Data
public class ThemeConfigVO {
    private String mode;
    private String brandColor;
    private Map<String, Object> glass;
    private Map<String, Object> background;
    /** 页脚：divider 分隔线透明度 0-100（0 = 无横线） */
    private Map<String, Object> footer;
}
