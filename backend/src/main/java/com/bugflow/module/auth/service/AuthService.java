package com.bugflow.module.auth.service;

import com.bugflow.common.BizException;
import com.bugflow.module.auth.dto.AuthDtos.LoginRequest;
import com.bugflow.module.auth.dto.AuthDtos.LoginResponse;
import com.bugflow.module.user.dto.UserDtos.UserView;
import com.bugflow.module.user.entity.User;
import com.bugflow.module.user.service.UserService;
import com.bugflow.security.CurrentUser;
import com.bugflow.security.JwtTokenProvider;
import com.bugflow.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public LoginResponse login(LoginRequest request) {
        User user = userService.findByUsername(request.username().trim());
        // 用户不存在与密码错误返回同一提示，避免暴露账号是否存在
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw BizException.badRequest("用户名或密码错误");
        }
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw BizException.forbidden("该账号已被禁用，请联系管理员");
        }

        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getName(), true);
        String token = tokenProvider.createToken(loginUser);
        return new LoginResponse(token, "Bearer", tokenProvider.getExpirationSeconds(),
                userService.viewOf(user));
    }

    public UserView currentUser() {
        User user = userService.requireUser(CurrentUser.id());
        return userService.viewOf(user);
    }
}
