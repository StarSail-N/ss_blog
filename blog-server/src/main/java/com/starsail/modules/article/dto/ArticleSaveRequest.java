package com.starsail.modules.article.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 文章新增/编辑入参。
 * 校验注解在 Controller 参数上加 @Valid 后自动生效，失败由全局异常处理统一返回。
 */
@Data
public class ArticleSaveRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过 200 字")
    private String title;

    @Size(max = 500, message = "摘要不能超过 500 字")
    private String summary;

    @NotBlank(message = "正文不能为空")
    private String content;

    private String cover;

    private Long categoryId;

    /** 0 草稿 / 1 发布 */
    private Integer status = 0;

    private Integer isTop = 0;

    /** 标签 ID 列表，保存时全量覆盖 */
    private List<Long> tagIds;
}
