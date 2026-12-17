package com.bugflow.module.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record ProjectSummary(
            Long id,
            String name,
            String description,
            Long pmUserId,
            String pmName,
            long versionCount,
            long issueCount,
            LocalDateTime createdAt
    ) {
    }

    public record VersionView(
            Long id,
            Long projectId,
            String name,
            String description,
            Long teamId,
            String teamName,
            long issueCount,
            LocalDateTime createdAt
    ) {
    }

    public record ProjectDetail(
            ProjectSummary project,
            List<VersionView> versions
    ) {
    }

    public record CreateProjectRequest(
            @NotBlank(message = "请填写项目名称")
            @Size(max = 32, message = "项目名称不能超过 32 个字符")
            String name,
            @Size(max = 200, message = "项目描述不能超过 200 个字符")
            String description,
            @NotNull(message = "请选择项目经理")
            Long pmUserId
    ) {
    }

    public record CreateVersionRequest(
            @NotBlank(message = "请填写版本号")
            String name,
            @Size(max = 200, message = "版本描述不能超过 200 个字符")
            String description,
            Long teamId
    ) {
    }
}
