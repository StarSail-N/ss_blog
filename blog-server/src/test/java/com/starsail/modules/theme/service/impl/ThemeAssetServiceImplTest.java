package com.starsail.modules.theme.service.impl;

import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.theme.vo.ThemeAssetCheckVO;
import com.starsail.modules.theme.vo.ThemeAssetVO;
import com.starsail.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 主题素材归档 / 备份 / 自愈单测（临时目录，不依赖 ES 与数据库）。
 * 覆盖：魔数嗅探 + 归档、类型与入口不匹配拒绝、主文件丢失自动从备份恢复、备份缺失自动补齐、非法地址与外部链接判断。
 */
class ThemeAssetServiceImplTest {

    /** 只需前 8 字节就能通过 PNG 魔数嗅探 */
    private static final byte[] PNG = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @TempDir
    Path tmp;

    private StorageService storage;
    private ThemeAssetServiceImpl service;

    @BeforeEach
    void setUp() {
        storage = mock(StorageService.class);
        service = new ThemeAssetServiceImpl(storage);
        ReflectionTestUtils.setField(service, "localDir", tmp.toString());
        ReflectionTestUtils.setField(service, "imageMaxMb", 20L);
        ReflectionTestUtils.setField(service, "videoMaxMb", 200L);
    }

    private Path write(String relative, byte[] bytes) throws Exception {
        Path p = tmp.resolve(relative);
        Files.createDirectories(p.getParent());
        Files.write(p, bytes);
        return p;
    }

    @Test
    void store_archives_to_theme_dir_and_writes_backup() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "wallpaper.png", "image/png", PNG);
        String rel = "theme/image/2026/12/uuid-test.png";
        when(storage.store(eq(file), eq("theme/image"), eq("png"))).thenAnswer(inv -> {
            write(rel, PNG);
            return new StorageService.StoredFile(rel, "/static/" + rel, PNG.length, "hash");
        });

        ThemeAssetVO vo = service.store(file, "image");

        assertTrue(vo.isValid());
        assertEquals("/static/" + rel, vo.getUrl());
        assertEquals("png", vo.getExt());
        assertEquals("theme-backup/" + rel, vo.getBackupPath());
        assertTrue(Files.exists(tmp.resolve(rel)));
        assertTrue(Files.exists(tmp.resolve("theme-backup/" + rel)));
    }

    @Test
    void store_rejects_kind_mismatch_and_unknown_content() {
        MockMultipartFile png = new MockMultipartFile("file", "a.png", "image/png", PNG);
        BizException mismatch = assertThrows(BizException.class, () -> service.store(png, "video"));
        assertEquals(ResultCode.PARAM_ERROR.getCode(), mismatch.getCode());

        MockMultipartFile fake = new MockMultipartFile("file", "fake.png", "image/png",
                "not an image".getBytes(StandardCharsets.UTF_8));
        BizException unknown = assertThrows(BizException.class, () -> service.store(fake, "image"));
        assertEquals(ResultCode.PARAM_ERROR.getCode(), unknown.getCode());
    }

    @Test
    void verify_restores_missing_main_from_backup_and_fills_backup() throws Exception {
        String rel = "theme/image/2026/12/a.png";
        String url = "/static/" + rel;
        write(rel, PNG);
        write("theme-backup/" + rel, PNG);
        Files.delete(tmp.resolve(rel));                       // 模拟主文件被误删

        ThemeAssetCheckVO r = service.verify(List.of(url));
        assertEquals(1, r.getTotal());
        assertEquals(1, r.getOk());
        assertEquals(1, r.getRestored());
        assertEquals(0, r.getLost());
        assertTrue(Files.exists(tmp.resolve(rel)), "主文件应从备份恢复");

        // 反向：主文件在、备份缺失 → 自动补备份
        Files.delete(tmp.resolve("theme-backup/" + rel));
        ThemeAssetCheckVO r2 = service.verify(List.of(url));
        assertEquals(1, r2.getBackedUp());
        assertTrue(Files.exists(tmp.resolve("theme-backup/" + rel)));
    }

    @Test
    void verify_reports_lost_when_both_missing_and_skips_external_urls() throws Exception {
        String url = "/static/theme/image/2026/12/gone.png";
        ThemeAssetCheckVO lost = service.verify(List.of(url));
        assertEquals(1, lost.getLost());
        assertEquals(0, lost.getOk());
        assertTrue(lost.getSummary().contains("丢失"));

        ThemeAssetCheckVO mixed = service.verify(List.of(url, "https://cdn.example.com/a.jpg"));
        assertEquals(2, mixed.getTotal());
        ThemeAssetCheckVO.Item ext = mixed.getItems().get(1);
        assertTrue(ext.isExternal());
        assertTrue(ext.isValid());

        // 非 /static/ 的本地路径（如被写坏的 Windows 路径）必须判非法，不能当外链放行
        ThemeAssetCheckVO bad = service.verify(List.of("F:/bad/a.png"));
        assertEquals(1, bad.getLost());
        assertFalse(bad.getItems().get(0).isExternal());
    }
}
