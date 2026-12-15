package com.starsail.modules.user.service;

import com.starsail.modules.user.dto.LoginRequest;
import com.starsail.modules.user.vo.LoginVO;

public interface AuthService {
    LoginVO login(LoginRequest req, String clientIp);
    void logout(String token);
}