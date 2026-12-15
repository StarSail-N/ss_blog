package com.starsail.modules.tag.service;

import com.starsail.modules.tag.dto.TagSaveRequest;
import com.starsail.modules.tag.vo.TagVO;

import java.util.List;

public interface TagService {
    /** 标签云（带文章数） */
    List<TagVO> cloud();

    /** 新增标签 */
    Long create(TagSaveRequest req);

    /** 编辑标签 */
    void update(Long id, TagSaveRequest req);

    /** 删除标签 */
    void delete(Long id);

    /** 合并标签：把 from 的文章转到 to，再删除 from */
    void merge(Long fromId, Long toId);
}
