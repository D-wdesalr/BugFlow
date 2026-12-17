package com.bugflow.module.user.dto;

import com.bugflow.common.enums.Role;
import com.bugflow.module.user.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class UserDtos {

    private UserDtos() {
    }

    public record TeamRoleView(
            Long teamId,
            String teamName,
            Role role,
            String roleLabel
    ) {
    }

    public record UserView(
            Long id,
            String username,
            String name,
            String email,
            String phone,
            List<TeamRoleView> roles,
            boolean active,
            LocalDateTime createdAt
    ) {
        public static UserView from(User user, List<TeamRoleView> roles) {
            return new UserView(user.getId(), user.getUsername(), user.getName(), user.getEmail(),
                    user.getPhone(), roles,
                    Boolean.TRUE.equals(user.getActive()), user.getCreatedAt());
        }
    }

    public record CreateUserRequest(
            @NotBlank(message = "请填写用户名")
            @Size(max = 32, message = "用户名不能超过 32 个字符")
            String username,
            @NotBlank(message = "请填写真实姓名")
            @Size(max = 32, message = "姓名不能超过 32 个字符")
            String name,
            @Email(message = "邮箱格式不正确")
            @Size(max = 64, message = "邮箱不能超过 64 个字符")
            String email,
            @Size(max = 32, message = "手机号不能超过 32 个字符")
            String phone,
            @NotBlank(message = "请设置初始密码")
            @Size(min = 6, max = 64, message = "初始密码长度需为 6-64 位")
            String password
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank(message = "请填写真实姓名")
            @Size(max = 32, message = "姓名不能超过 32 个字符")
            String name,
            @Email(message = "邮箱格式不正确")
            @Size(max = 64, message = "邮箱不能超过 64 个字符")
            String email,
            @Size(max = 32, message = "手机号不能超过 32 个字符")
            String phone
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "请填写新密码")
            @Size(min = 6, max = 64, message = "密码长度需为 6-64 位")
            String password
    ) {
    }

    public record UpdateStatusRequest(
            @NotNull(message = "请指定启用状态")
            Boolean active
    ) {
    }
}
