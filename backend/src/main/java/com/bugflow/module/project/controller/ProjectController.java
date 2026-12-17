package com.bugflow.module.project.controller;

import com.bugflow.common.ApiResponse;
import com.bugflow.common.PageResult;
import com.bugflow.common.enums.Role;
import com.bugflow.module.project.dto.ProjectDtos.CreateProjectRequest;
import com.bugflow.module.project.dto.ProjectDtos.CreateVersionRequest;
import com.bugflow.module.project.dto.ProjectDtos.ProjectDetail;
import com.bugflow.module.project.dto.ProjectDtos.ProjectSummary;
import com.bugflow.module.project.dto.ProjectDtos.VersionView;
import com.bugflow.module.project.service.ProjectService;
import com.bugflow.security.TeamRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final TeamRoleService teamRoleService;

    /**
     * 项目管理列表：任一团队中的 ADMIN / PM 可访问。
     */
    @GetMapping
    public ApiResponse<PageResult<ProjectSummary>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword) {
        teamRoleService.requireAnywhere(Role.ADMIN, Role.PM);
        return ApiResponse.ok(projectService.page(page, size, keyword));
    }

    /**
     * 当前用户参与的项目，供登录后的项目版本选择弹窗使用，所有团队角色可访问。
     */
    @GetMapping("/my")
    public ApiResponse<List<ProjectSummary>> myProjects() {
        return ApiResponse.ok(projectService.myProjects());
    }

    @GetMapping("/{id}")
    public ApiResponse<ProjectDetail> detail(@PathVariable Long id) {
        teamRoleService.requireProjectManager(id);
        return ApiResponse.ok(projectService.detail(id));
    }

    @GetMapping("/{projectId}/versions")
    public ApiResponse<List<VersionView>> versions(@PathVariable Long projectId) {
        teamRoleService.requireProjectMember(projectId);
        return ApiResponse.ok(projectService.versionsOf(projectId));
    }

    @PostMapping
    public ApiResponse<ProjectSummary> create(@Valid @RequestBody CreateProjectRequest request) {
        teamRoleService.requireAnywhere(Role.ADMIN, Role.PM);
        return ApiResponse.ok(projectService.create(request));
    }

    @PostMapping("/{projectId}/versions")
    public ApiResponse<VersionView> createVersion(@PathVariable Long projectId,
                                                 @Valid @RequestBody CreateVersionRequest request) {
        teamRoleService.requireProjectManager(projectId);
        return ApiResponse.ok(projectService.createVersion(projectId, request));
    }
}
