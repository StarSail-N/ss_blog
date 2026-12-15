package com.starsail.modules.tag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/** 标签新增/编辑入参 */
@Data
public class TagSaveRequest {
    @NotBlank(message = "标签名不能为空")
    private String name;

    @Pattern(regexp = "^[a-z0-9-]+$", message = "别名只能包含小写字母、数字和连字符")
    private String slug;
}
