package com.starsail.modules.tag.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.article.entity.ArticleTag;
import com.starsail.modules.article.mapper.ArticleTagMapper;
import com.starsail.modules.tag.dto.TagSaveRequest;
import com.starsail.modules.tag.entity.Tag;
import com.starsail.modules.tag.mapper.TagMapper;
import com.starsail.modules.tag.service.TagService;
import com.starsail.modules.tag.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 标签服务实现。
 * 注意：这里重写了之前残缺的「方法碎片」版本——原文件只有两个方法体，
 * 没有 class 声明、没有依赖注入，所以编译直接失败。
 */
@Service
@RequiredArgsConstructor
public class TagServiceImpl implements TagService {

    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;

    @Override
    public List<TagVO> cloud() {
        return tagMapper.selectCloud();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TagSaveRequest req) {
        Long exists = tagMapper.selectCount(Wrappers.<Tag>lambdaQuery().eq(Tag::getSlug, req.getSlug()));
        if (exists > 0) {
            throw new BizException(ResultCode.CONFLICT, "别名已被占用：" + req.getSlug());
        }
        Tag t = new Tag();
        t.setName(req.getName());
        t.setSlug(req.getSlug());
        tagMapper.insert(t);
        return t.getId();
    }

    @Override
    public void update(Long id, TagSaveRequest req) {
        Tag t = new Tag();
        t.setId(id);
        t.setName(req.getName());
        t.setSlug(req.getSlug());
        tagMapper.updateById(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // 删除标签时，先清掉文章的关联，避免留下指向已删标签的脏数据
        articleTagMapper.delete(Wrappers.<ArticleTag>lambdaQuery().eq(ArticleTag::getTagId, id));
        tagMapper.deleteById(id);
    }

    /** 标签合并：INSERT IGNORE 处理重复关联（唯一键冲突自动跳过） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void merge(Long fromId, Long toId) {
        if (fromId.equals(toId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不能合并到自己");
        }
        articleTagMapper.mergeRelation(fromId, toId);
        articleTagMapper.delete(Wrappers.<ArticleTag>lambdaQuery().eq(ArticleTag::getTagId, fromId));
        tagMapper.deleteById(fromId);
    }
}
