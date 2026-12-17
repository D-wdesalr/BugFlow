package com.bugflow.module.user.controller;

import com.bugflow.common.ApiResponse;
import com.bugflow.common.PageResult;
import com.bugflow.common.enums.Role;
import com.bugflow.module.user.dto.UserDtos.CreateUserRequest;
import com.bugflow.module.user.dto.UserDtos.ResetPasswordRequest;
import com.bugflow.module.user.dto.UserDtos.UpdateStatusRequest;
import com.bugflow.module.user.dto.UserDtos.UpdateUserRequest;
import com.bugflow.module.user.dto.UserDtos.UserView;
import com.bugflow.module.user.service.UserService;
import com.bugflow.security.TeamRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final TeamRoleService teamRoleService;

    @GetMapping
    public ApiResponse<PageResult<UserView>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword) {
        teamRoleService.requireGlobalAdmin();
        return ApiResponse.ok(userService.page(page, size, keyword));
    }

    /**
     * 团队成员选择器使用：项目经理在任一团队中具有 PM 角色即可读取。
     */
    @GetMapping("/options")
    public ApiResponse<List<UserView>> options() {
        teamRoleService.requireAnywhere(Role.ADMIN, Role.PM);
        return ApiResponse.ok(userService.activeUsers());
    }

    @PostMapping
    public ApiResponse<UserView> create(@Valid @RequestBody CreateUserRequest request) {
        teamRoleService.requireGlobalAdmin();
        return ApiResponse.ok(userService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<UserView> update(@PathVariable Long id,
                                        @Valid @RequestBody UpdateUserRequest request) {
        teamRoleService.requireGlobalAdmin();
        return ApiResponse.ok(userService.update(id, request));
    }

    @PutMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id,
                                           @Valid @RequestBody ResetPasswordRequest request) {
        teamRoleService.requireGlobalAdmin();
        userService.resetPassword(id, request);
        return ApiResponse.ok();
    }

    @PutMapping("/{id}/status")
    public ApiResponse<UserView> updateStatus(@PathVariable Long id,
                                              @Valid @RequestBody UpdateStatusRequest request) {
        teamRoleService.requireGlobalAdmin();
        return ApiResponse.ok(userService.updateStatus(id, request.active()));
    }
}
