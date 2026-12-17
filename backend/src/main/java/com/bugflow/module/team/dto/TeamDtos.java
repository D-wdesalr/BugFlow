package com.bugflow.module.team.dto;

import com.bugflow.common.enums.Role;

import java.time.LocalDateTime;
import java.util.List;

public final class TeamDtos {

    private TeamDtos() {
    }

    public record TeamSummary(
            Long id,
            String name,
            String description,
            long memberCount,
            long versionCount,
            LocalDateTime createdAt
    ) {
    }

    public record MemberView(
            Long userId,
            String username,
            String name,
            Role role,
            String roleLabel,
            boolean active
    ) {
    }

    public record TeamDetail(
            Long id,
            String name,
            String description,
            long memberCount,
            LocalDateTime createdAt,
            List<String> referencedVersions,
            List<MemberView> members
    ) {
    }

    public record CreateTeamRequest(
            @jakarta.validation.constraints.NotBlank(message = "请填写团队名称")
            @jakarta.validation.constraints.Size(max = 32, message = "团队名称不能超过 32 个字符")
            String name,
            @jakarta.validation.constraints.Size(max = 200, message = "团队描述不能超过 200 个字符")
            String description
    ) {
    }

    public record AddMembersRequest(
            @jakarta.validation.constraints.NotEmpty(message = "请至少选择一名用户")
            List<Long> userIds,
            @jakarta.validation.constraints.NotNull(message = "请选择统一角色")
            Role role
    ) {
    }

    public record UpdateMemberRoleRequest(
            @jakarta.validation.constraints.NotNull(message = "请选择角色")
            Role role
    ) {
    }
}
