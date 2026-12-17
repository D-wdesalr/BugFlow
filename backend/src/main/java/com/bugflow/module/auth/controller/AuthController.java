package com.bugflow.module.auth.controller;

import com.bugflow.common.ApiResponse;
import com.bugflow.module.auth.dto.AuthDtos.LoginRequest;
import com.bugflow.module.auth.dto.AuthDtos.LoginResponse;
import com.bugflow.module.auth.service.AuthService;
import com.bugflow.module.user.dto.UserDtos.UserView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserView> me() {
        return ApiResponse.ok(authService.currentUser());
    }
}
