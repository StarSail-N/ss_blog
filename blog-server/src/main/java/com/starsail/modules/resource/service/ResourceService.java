package com.starsail.modules.resource.service;

import com.starsail.common.PageResult;
import com.starsail.modules.resource.entity.Resource;
import com.starsail.modules.resource.vo.ResourceVO;
import org.springframework.web.multipart.MultipartFile;

/** 【Service 接口】资源上传、列表、下载、删除。 */
public interface ResourceService {
    PageResult<ResourceVO> page(Integer categoryId, String keyword, int pageNum, int pageSize);
    Long upload(MultipartFile file, String name, String description, Long categoryId);
    Resource getById(Long id);
    void incrDownload(Long id, String visitorId);
    /** 只改元信息（名称 / 描述 / 分类），不动文件本身 */
    void update(Long id, Resource patch);
    void delete(Long id);
}
