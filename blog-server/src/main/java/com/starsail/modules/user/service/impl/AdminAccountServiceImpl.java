package com.starsail.modules.user.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.user.dto.AdminSaveRequest;
import com.starsail.modules.user.entity.User;
import com.starsail.modules.user.mapper.UserMapper;
import com.starsail.modules.user.service.AdminAccountService;
import com.starsail.modules.user.vo.AdminVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 【Service 实现】管理员账号管理。
 *
 * 三条安全约束（写在这里，修改时不要绕过）：
 * 1. 密码只以 BCrypt 密存入库；查询接口用 AdminVO 组装，绝不回传 password 列；
 * 2. 用户名全局唯一（逻辑删除的行不算冲突，MP 的 @TableLogic 自动加 deleted=0）；
 * 3. 改自己的用户名/密码后，旧 Token 仍在有效期内（JWT 无状态）；
 *    单管理员自用可接受，若要多账号强管控需加 token_version 字段比对（见架构文档已知限制）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAccountServiceImpl implements AdminAccountService {

    /** 字母开头，后面 2-29 位字母数字下划线 → 总长 3-30 */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_]{2,29}$");
    private static final int PWD_MIN = 6;
    private static final int PWD_MAX = 64;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public List<AdminVO> list() {
        return userMapper.selectList(Wrappers.<User>lambdaQuery().orderByAsc(User::getId))
                .stream().map(this::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(AdminSaveRequest req) {
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        checkUsername(username);

        String password = req.getPassword();
        if (password == null || password.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请填写初始密码");
        }
        checkPassword(password);

        Long dup = userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (dup != null && dup > 0) {
            throw new BizException(ResultCode.CONFLICT, "用户名已存在：" + username);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));   // 只存哈希，永不解密
        user.setNickname(blankToDefault(req.getNickname(), username));
        userMapper.insert(user);
        log.info("新增管理员账号: id={}, username={}", user.getId(), username);
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AdminSaveRequest req) {
        User old = userMapper.selectById(id);
        if (old == null) {
            throw new BizException(ResultCode.NOT_FOUND, "管理员账号不存在");
        }

        User patch = new User();
        patch.setId(id);

        // 用户名：非空才改；改了要防撞名（排除自己）
        if (req.getUsername() != null && !req.getUsername().trim().isEmpty()) {
            String username = req.getUsername().trim();
            checkUsername(username);
            if (!username.equals(old.getUsername())) {
                Long dup = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                        .eq(User::getUsername, username).ne(User::getId, id));
                if (dup != null && dup > 0) {
                    throw new BizException(ResultCode.CONFLICT, "用户名已存在：" + username);
                }
                patch.setUsername(username);
            }
        }

        // 密码：留空 = 不改（前端编辑时密码框始终为空，避免误改）
        if (req.getPassword() != null && !req.getPassword().isEmpty()) {
            checkPassword(req.getPassword());
            patch.setPassword(passwordEncoder.encode(req.getPassword()));
        }

        if (req.getNickname() != null && !req.getNickname().trim().isEmpty()) {
            String nickname = req.getNickname().trim();
            if (nickname.length() > 50) {
                throw new BizException(ResultCode.PARAM_ERROR, "昵称不能超过 50 个字");
            }
            patch.setNickname(nickname);
        }

        // 一个字段都没传时直接返回：MyBatis-Plus 的 updateById 在实体全 null 时会生成
        // 没有 SET 子句的 UPDATE，抛 SQL 语法错（500），不该让空提交触发
        if (patch.getUsername() == null && patch.getPassword() == null && patch.getNickname() == null) {
            return;
        }
        // updateById 默认忽略 null 字段：上面三个字段谁为 null 就保持原样
        userMapper.updateById(patch);
        log.info("修改管理员账号: id={}, 改用户名={}, 改密码={}",
                id, patch.getUsername() != null, patch.getPassword() != null);
    }

    private void checkUsername(String username) {
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BizException(ResultCode.PARAM_ERROR,
                    "用户名需以字母开头，3-30 位字母、数字或下划线");
        }
    }

    private void checkPassword(String password) {
        if (password.length() < PWD_MIN || password.length() > PWD_MAX) {
            throw new BizException(ResultCode.PARAM_ERROR,
                    "密码长度需为 " + PWD_MIN + "-" + PWD_MAX + " 位");
        }
    }

    private String blankToDefault(String v, String def) {
        return (v == null || v.trim().isEmpty()) ? def : v.trim();
    }

    private AdminVO toVO(User u) {
        AdminVO vo = new AdminVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setNickname(u.getNickname());
        vo.setLastLoginAt(u.getLastLoginAt());
        vo.setCreateTime(u.getCreateTime());
        return vo;
    }
}
