package com.starsail.storage;

import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 本地存储单测：路径安全、扩展名白名单字符、扩展名纠偏、SHA-256。
 */
class LocalStorageServiceImplTest {

    @TempDir
    Path tmp;

    private LocalStorageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LocalStorageServiceImpl();
        ReflectionTestUtils.setField(service, "localDir", tmp.toString());
        ReflectionTestUtils.setField(service, "publicPrefix", "/static");
    }

    private MockMultipartFile file(String name, String content) {
        return new MockMultipartFile("file", name, "image/png", content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void store_writes_under_category_and_returns_url_hash_size() throws Exception {
        StorageService.StoredFile sf = service.store(file("avatar.PNG", "hello"), "site");

        assertTrue(sf.path().startsWith("site/"), sf.path());
        assertTrue(sf.path().endsWith(".png"));
        assertEquals("/static/" + sf.path(), sf.url());
        assertEquals(5, sf.size());
        assertEquals(64, sf.sha256().length());
        assertTrue(Files.exists(tmp.resolve(sf.path())));
    }

    @Test
    void extOverride_wins_over_original_filename() {
        StorageService.StoredFile sf = service.store(file("x.png", "a"), "site", "WEBP");
        assertTrue(sf.path().endsWith(".webp"), "应按真实文件头类型纠偏扩展名");
    }

    @Test
    void illegal_ext_or_category_is_rejected_or_sanitized() {
        // 扩展名含路径/非法字符 → 直接拒绝（不透传进文件名）
        for (String bad : new String[]{"../x", "png/../evil", "p n g", "png;rm"}) {
            BizException ex = assertThrows(BizException.class,
                    () -> service.store(file("x.png", "a"), "site", bad), "ext=" + bad);
            assertEquals(ResultCode.PARAM_ERROR.getCode(), ex.getCode());
        }
        // 没有扩展名的原始文件也拒绝
        assertThrows(BizException.class, () -> service.store(file("noext", "a"), "site"));

        // category 里的特殊字符被清洗，不会逃出 upload 根目录
        StorageService.StoredFile sf = service.store(file("a.png", "a"), "../site/../x");
        assertTrue(sf.path().startsWith("sitex/") || sf.path().startsWith("site/"), sf.path());
        assertTrue(tmp.resolve(sf.path()).toAbsolutePath().normalize().startsWith(tmp.toAbsolutePath().normalize()));
    }

    @Test
    void delete_only_works_inside_base_dir() throws Exception {
        Path outside = tmp.resolveSibling("outside-" + System.nanoTime() + ".txt");
        Files.writeString(outside, "keep");
        try {
            service.delete("../" + outside.getFileName());
            assertTrue(Files.exists(outside), "路径穿越的删除必须被拒绝");
        } finally {
            Files.deleteIfExists(outside);
        }
    }
}
