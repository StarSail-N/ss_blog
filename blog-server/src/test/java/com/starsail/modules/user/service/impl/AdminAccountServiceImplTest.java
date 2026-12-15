package com.starsail.modules.user.service.impl;

import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.user.dto.AdminSaveRequest;
import com.starsail.modules.user.entity.User;
import com.starsail.modules.user.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 管理员账号规则单测（不依赖 Spring 容器 / 数据库）。
 * 覆盖：用户名正则、密码长度、重名 40901、BCrypt 只存密文、空改动不写库、改密只写哈希。
 */
class AdminAccountServiceImplTest {

    private UserMapper userMapper;
    private PasswordEncoder encoder;
    private AdminAccountServiceImpl service;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        encoder = mock(PasswordEncoder.class);
        service = new AdminAccountServiceImpl(userMapper, encoder);
    }

    private AdminSaveRequest req(String username, String password, String nickname) {
        AdminSaveRequest r = new AdminSaveRequest();
        r.setUsername(username);
        r.setPassword(password);
        r.setNickname(nickname);
        return r;
    }

    @Test
    void create_ok_and_password_is_encoded() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(encoder.encode("init1234")).thenReturn("BCRYPT_HASH");
        doAnswer(inv -> {
            ((User) inv.getArgument(0)).setId(9L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        Long id = service.create(req(" alice_01 ", "init1234", "Alice"));

        assertEquals(9L, id);
        ArgumentCaptor<User> cap = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(cap.capture());
        assertEquals("alice_01", cap.getValue().getUsername());   // 用户名去空格
        assertEquals("BCRYPT_HASH", cap.getValue().getPassword()); // 入库的是密文
        assertEquals("Alice", cap.getValue().getNickname());
        verify(encoder).encode("init1234");
    }

    @Test
    void create_invalid_username_rejected() {
        for (String bad : new String[]{"ab", "1abc", "a-b", "中文名", "a".repeat(31)}) {
            BizException ex = assertThrows(BizException.class,
                    () -> service.create(req(bad, "init1234", null)), bad);
            assertEquals(ResultCode.PARAM_ERROR.getCode(), ex.getCode(), bad);
        }
        verifyNoInteractions(userMapper, encoder);
    }

    @Test
    void create_short_or_too_long_password_rejected() {
        assertThrows(BizException.class, () -> service.create(req("goodname", "123", null)));
        assertThrows(BizException.class, () -> service.create(req("goodname", "x".repeat(65), null)));
    }

    @Test
    void create_duplicate_username_conflict() {
        when(userMapper.selectCount(any())).thenReturn(1L);
        BizException ex = assertThrows(BizException.class, () -> service.create(req("admin", "init1234", null)));
        assertEquals(ResultCode.CONFLICT.getCode(), ex.getCode());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void update_empty_payload_is_noop() {
        User old = new User();
        old.setId(1L);
        old.setUsername("admin");
        when(userMapper.selectById(1L)).thenReturn(old);

        service.update(1L, req(null, null, null));

        verify(userMapper, never()).updateById(any(User.class));   // 不再生成无 SET 的 UPDATE
    }

    @Test
    void update_only_password_encodes_and_keeps_other_fields_null() {
        User old = new User();
        old.setId(1L);
        old.setUsername("admin");
        when(userMapper.selectById(1L)).thenReturn(old);
        when(encoder.encode("newpass123")).thenReturn("NEW_HASH");

        service.update(1L, req(null, "newpass123", null));

        ArgumentCaptor<User> cap = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(cap.capture());
        assertEquals("NEW_HASH", cap.getValue().getPassword());
        assertNull(cap.getValue().getUsername());
        assertNull(cap.getValue().getNickname());
    }

    @Test
    void update_duplicate_username_conflict() {
        User old = new User();
        old.setId(2L);
        old.setUsername("alice");
        when(userMapper.selectById(2L)).thenReturn(old);
        when(userMapper.selectCount(any())).thenReturn(1L);

        BizException ex = assertThrows(BizException.class, () -> service.update(2L, req("admin", null, null)));
        assertEquals(ResultCode.CONFLICT.getCode(), ex.getCode());
        verify(userMapper, never()).updateById(any(User.class));
    }

    @Test
    void update_unknown_id_not_found() {
        when(userMapper.selectById(99L)).thenReturn(null);
        BizException ex = assertThrows(BizException.class, () -> service.update(99L, req("x", null, null)));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getCode());
    }
}
