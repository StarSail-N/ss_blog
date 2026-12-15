package com.starsail.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * 【接口】存储抽象层 —— 这是"依赖倒置"的实际应用。
 * 业务代码只依赖这个接口，不关心文件到底存本地还是 OSS。
 * 将来换云存储，只需新增一个实现类，业务代码一行不用改。
 */
public interface StorageService {

    /** 保存文件，返回相对路径、访问URL、大小、SHA-256 */
    StoredFile store(MultipartFile file, String category);

    /**
     * 保存文件，但强制使用指定扩展名。
     * 场景：上传的 .png 实际内容是 WebP（真实发生过），按文件头纠偏，
     * 否则静态服务器会按错误 MIME 返回，个别浏览器会拒绝渲染。
     */
    StoredFile store(MultipartFile file, String category, String extOverride);

    /** 删除文件（按相对路径） */
    void delete(String path);

    /** 相对路径 → 可访问 URL */
    String getUrl(String path);

    /** 存储结果（Java record：不可变数据载体） */
    record StoredFile(String path, String url, long size, String sha256) {}
}
