package com.bugflow.module.team.controller;

import com.bugflow.common.ApiResponse;
import com.bugflow.common.PageResult;
import com.bugflow.common.enums.Role;
import com.bugflow.module.team.dto.TeamDtos.AddMembersRequest;
import com.bugflow.module.team.dto.TeamDtos.CreateTeamRequest;
import com.bugflow.module.team.dto.TeamDtos.TeamDetail;
import com.bugflow.module.team.dto.TeamDtos.TeamSummary;
import com.bugflow.module.team.dto.TeamDtos.UpdateMemberRoleRequest;
import com.bugflow.module.team.service.TeamService;
import com.bugflow.security.TeamRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final TeamRoleService teamRoleService;

    @GetMapping
    public ApiResponse<PageResult<TeamSummary>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword) {
        teamRoleService.requireAnywhere(Role.ADMIN, Role.PM);
        return ApiResponse.ok(teamService.page(page, size, keyword));
    }

    @PostMapping
    public ApiResponse<TeamSummary> create(@Valid @RequestBody CreateTeamRequest request) {
        teamRoleService.requireAnywhere(Role.ADMIN, Role.PM);
        return ApiResponse.ok(teamService.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<TeamDetail> detail(@PathVariable Long id) {
        teamRoleService.requireTeamManager(id);
        return ApiResponse.ok(teamService.detail(id));
    }

    @PostMapping("/{teamId}/members")
    public ApiResponse<TeamDetail> addMembers(@PathVariable Long teamId,
                                              @Valid @RequestBody AddMembersRequest request) {
        teamRoleService.requireTeamManager(teamId);
        return ApiResponse.ok(teamService.addMembers(teamId, request));
    }

    @PutMapping("/{teamId}/members/{userId}")
    public ApiResponse<TeamDetail> updateMemberRole(@PathVariable Long teamId,
                                                    @PathVariable Long userId,
                                                    @Valid @RequestBody UpdateMemberRoleRequest request) {
        teamRoleService.requireTeamManager(teamId);
        return ApiResponse.ok(teamService.updateMemberRole(teamId, userId, request.role()));
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    public ApiResponse<TeamDetail> removeMember(@PathVariable Long teamId, @PathVariable Long userId) {
        teamRoleService.requireTeamManager(teamId);
        return ApiResponse.ok(teamService.removeMember(teamId, userId));
    }
}
