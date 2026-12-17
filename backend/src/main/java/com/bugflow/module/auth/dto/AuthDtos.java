package com.bugflow.module.auth.dto;

import com.bugflow.module.user.dto.UserDtos.UserView;
import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "请输入用户名")
            String username,
            @NotBlank(message = "请输入密码")
            String password
    ) {
    }

    public record LoginResponse(
            String token,
            String tokenType,
            long expiresIn,
            UserView user
    ) {
    }
}
