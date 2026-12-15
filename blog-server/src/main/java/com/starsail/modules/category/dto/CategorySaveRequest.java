package com.starsail.modules.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CategorySaveRequest {
    @NotBlank(message = "分类名不能为空")
    private String name;

    /** slug 只允许小写字母、数字与连字符，用于前台 URL */
    @Pattern(regexp = "^[a-z0-9-]+$", message = "别名只能包含小写字母、数字和连字符")
    private String slug;

    private String description;
    private Integer sort = 0;
}