package com.starsail.modules.resource.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.starsail.common.BizException;
import com.starsail.common.PageResult;
import com.starsail.common.ResultCode;
import com.starsail.modules.resource.entity.Resource;
import com.starsail.modules.resource.mapper.ResourceMapper;
import com.starsail.modules.resource.service.ResourceService;
import com.starsail.modules.resource.vo.ResourceVO;
import com.starsail.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.function.Function;

/**
 * 【Service 实现类】资源业务。
 * 关键设计：
 * 1. 上传走 StorageService 抽象（不写死本地路径）
 * 2. SHA-256 相同则秒传（删掉刚存的副本，直接返回旧记录）
 * 3. 下载计数走 Redis 去重，30 分钟同一访客只算一次
 */
@Service
@RequiredArgsConstructor
public class ResourceServiceImpl implements ResourceService {

    private final ResourceMapper mapper;
    private final StorageService storageService;
    private final StringRedisTemplate redis;

    @Value("${blog.upload.resource-max-mb:100}")
    private long maxMb;

    @Override
    public PageResult<ResourceVO> page(Integer categoryId, String keyword, int pageNum, int pageSize) {
        IPage<Resource> page = mapper.selectPage(
                new Page<>(Math.max(pageNum, 1), Math.min(Math.max(pageSize, 1), 50)),
                Wrappers.<Resource>lambdaQuery()
                        .eq(categoryId != null, Resource::getCategoryId, categoryId)
                        .like(StringUtils.hasText(keyword), Resource::getName, keyword)
                        .orderByDesc(Resource::getCreateTime));

        Function<Resource, ResourceVO> toVO = r -> {
            ResourceVO vo = new ResourceVO();
            vo.setId(r.getId());
            vo.setName(r.getName());
            vo.setDescription(r.getDescription());
            vo.setCategoryId(r.getCategoryId());
            vo.setExt(r.getExt());
            vo.setSize(r.getSize());
            vo.setUrl(storageService.getUrl(r.getPath()));
            vo.setThumbPath(r.getThumbPath());
            vo.setDownloadCount(r.getDownloadCount());
            vo.setCreateTime(r.getCreateTime());
            return vo;
        };
        return PageResult.of(page, toVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long upload(MultipartFile file, String name, String description, Long categoryId) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件为空");
        }
        if (file.getSize() > maxMb * 1024 * 1024) {
            throw new BizException(ResultCode.FILE_TOO_LARGE, "文件超过 " + maxMb + "MB");
        }
        StorageService.StoredFile stored = storageService.store(file, "resource");

        // 秒传：同哈希已存在则删除副本，返回旧记录 ID
        Resource same = mapper.selectOne(Wrappers.<Resource>lambdaQuery()
                .eq(Resource::getHash, stored.sha256()).last("LIMIT 1"));
        if (same != null) {
            storageService.delete(stored.path());
            return same.getId();
        }

        String ext = stored.path().substring(stored.path().lastIndexOf('.') + 1).toLowerCase();
        Resource r = new Resource();
        r.setName(StringUtils.hasText(name) ? name : file.getOriginalFilename());
        r.setDescription(description);
        r.setCategoryId(categoryId);
        r.setPath(stored.path());
        r.setOriginalName(file.getOriginalFilename());
        r.setExt(ext);
        r.setMimeType(file.getContentType());
        r.setSize(stored.size());
        r.setHash(stored.sha256());
        r.setDownloadCount(0L);
        mapper.insert(r);
        return r.getId();
    }

    @Override
    public Resource getById(Long id) {
        Resource r = mapper.selectById(id);
        if (r == null) throw new BizException(ResultCode.NOT_FOUND, "资源不存在");
        return r;
    }

    @Override
    public void incrDownload(Long id, String visitorId) {
        String key = "res:dl:dedup:" + id + ":" + visitorId;
        Boolean first = redis.opsForValue().setIfAbsent(key, "1", Duration.ofMinutes(30));
        if (Boolean.TRUE.equals(first)) {
            redis.opsForHash().increment("resource:dl:incr", String.valueOf(id), 1);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, Resource patch) {
        getById(id);                       // 不存在直接抛 404，避免静默失败
        Resource upd = new Resource();
        upd.setId(id);
        // 只允许改这三个字段：文件本身不允许替换（换文件等于换资源，应重新上传）
        upd.setName(patch.getName());
        upd.setDescription(patch.getDescription());
        upd.setCategoryId(patch.getCategoryId());
        mapper.updateById(upd);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Resource r = getById(id);
        mapper.deleteById(id);
        storageService.delete(r.getPath());
    }
}
