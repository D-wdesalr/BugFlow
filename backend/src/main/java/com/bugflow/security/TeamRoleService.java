package com.bugflow.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bugflow.common.BizException;
import com.bugflow.common.enums.Role;
import com.bugflow.module.project.entity.Version;
import com.bugflow.module.project.mapper.VersionMapper;
import com.bugflow.module.team.entity.Team;
import com.bugflow.module.team.entity.TeamMember;
import com.bugflow.module.team.mapper.TeamMapper;
import com.bugflow.module.team.mapper.TeamMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 唯一的角色来源：团队成员关系 team_member.member_role。
 * 用户表不再保存固定角色，所有接口按“当前用户在被访问团队中的角色”鉴权。
 */
@Service
@RequiredArgsConstructor
public class TeamRoleService {

    private final TeamMemberMapper teamMemberMapper;
    private final TeamMapper teamMapper;
    private final VersionMapper versionMapper;

    public record TeamRoleInfo(Long teamId, String teamName, Role role) {
    }

    public Role roleInTeam(Long teamId, Long userId) {
        if (teamId == null || userId == null) {
            return null;
        }
        TeamMember member = teamMemberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId)
                .last("limit 1"));
        return member == null ? null : member.getRole();
    }

    public Set<Role> rolesInTeam(Long teamId, Long userId) {
        Role role = roleInTeam(teamId, userId);
        return role == null ? Set.of() : Set.of(role);
    }

    public Set<Role> rolesOfVersion(Long projectId, Long versionId) {
        Version version = requireVersion(projectId, versionId);
        if (version.getTeamId() == null) {
            return Set.of();
        }
        return rolesInTeam(version.getTeamId(), CurrentUser.id());
    }

    public Set<Role> rolesOfProject(Long projectId, Long userId) {
        List<Version> versions = versionMapper.selectList(new LambdaQueryWrapper<Version>()
                .eq(Version::getProjectId, projectId)
                .isNotNull(Version::getTeamId));
        Set<Long> teamIds = versions.stream().map(Version::getTeamId)
                .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        if (teamIds.isEmpty()) {
            return Set.of();
        }
        return teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getUserId, userId)
                        .in(TeamMember::getTeamId, teamIds))
                .stream().map(TeamMember::getRole)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }

    public Set<Role> rolesOfUser(Long userId) {
        return teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getUserId, userId))
                .stream().map(TeamMember::getRole)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }

    public List<TeamRoleInfo> teamRolesOfUser(Long userId) {
        List<TeamMember> members = teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getUserId, userId)
                .orderByAsc(TeamMember::getTeamId));
        return toInfos(members);
    }

    public Map<Long, List<TeamRoleInfo>> teamRolesOfUsers(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        List<TeamMember> members = teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                .in(TeamMember::getUserId, userIds));
        Map<Long, String> teamNames = teamNames(members.stream().map(TeamMember::getTeamId)
                .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
        Map<Long, List<TeamRoleInfo>> result = new HashMap<>();
        for (TeamMember member : members) {
            result.computeIfAbsent(member.getUserId(), key -> new ArrayList<>())
                    .add(new TeamRoleInfo(member.getTeamId(),
                            teamNames.getOrDefault(member.getTeamId(), "未知团队"), member.getRole()));
        }
        return result;
    }

    /**
     * 团队内每个操作人的角色，用于操作日志展示，避免逐条查询。
     */
    public Map<Long, Role> rolesInTeamForUsers(Long teamId, Collection<Long> userIds) {
        if (teamId == null || userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Role> result = new LinkedHashMap<>();
        teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
                        .in(TeamMember::getUserId, userIds))
                .forEach(member -> result.put(member.getUserId(), member.getRole()));
        return result;
    }

    public boolean isAdmin(Long userId) {
        return rolesOfUser(userId).contains(Role.ADMIN);
    }

    public boolean hasAnyRoleAnywhere(Long userId, Role... roles) {
        Set<Role> owned = rolesOfUser(userId);
        for (Role role : roles) {
            if (owned.contains(role)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAnyRoleInProject(Long projectId, Long userId, Role... roles) {
        Set<Role> owned = rolesOfProject(projectId, userId);
        for (Role role : roles) {
            if (owned.contains(role)) {
                return true;
            }
        }
        return false;
    }

    public void requireGlobalAdmin() {
        if (!isAdmin(CurrentUser.id())) {
            throw BizException.forbidden("仅管理员可执行该操作");
        }
    }

    public void requireAnywhere(Role... roles) {
        if (!hasAnyRoleAnywhere(CurrentUser.id(), roles)) {
            throw BizException.forbidden("当前团队角色无权执行该操作");
        }
    }

    public void requireTeamManager(Long teamId) {
        if (isAdmin(CurrentUser.id())) {
            return;
        }
        if (roleInTeam(teamId, CurrentUser.id()) != Role.PM) {
            throw BizException.forbidden("仅该团队的项目经理可管理团队成员");
        }
    }

    public void requireProjectManager(Long projectId) {
        if (isAdmin(CurrentUser.id())) {
            return;
        }
        if (!hasAnyRoleInProject(projectId, CurrentUser.id(), Role.PM)) {
            throw BizException.forbidden("仅该项目的项目经理或管理员可执行该操作");
        }
    }

    public void requireProjectMember(Long projectId) {
        if (isAdmin(CurrentUser.id())) {
            return;
        }
        if (rolesOfProject(projectId, CurrentUser.id()).isEmpty()) {
            throw BizException.forbidden("您不在该项目所属团队，无权访问");
        }
    }

    public void requireVersionAccess(Long projectId, Long versionId) {
        if (isAdmin(CurrentUser.id())) {
            return;
        }
        if (rolesOfVersion(projectId, versionId).isEmpty()) {
            throw BizException.forbidden("您不在该版本所属团队，无权访问该版本数据");
        }
    }

    public Version requireVersion(Long projectId, Long versionId) {
        Version version = versionMapper.selectById(versionId);
        if (version == null) {
            throw BizException.notFound("版本不存在");
        }
        if (!Objects.equals(version.getProjectId(), projectId)) {
            throw BizException.badRequest("版本不属于该项目");
        }
        return version;
    }

    private List<TeamRoleInfo> toInfos(List<TeamMember> members) {
        if (members.isEmpty()) {
            return List.of();
        }
        Map<Long, String> teamNames = teamNames(members.stream().map(TeamMember::getTeamId)
                .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
        return members.stream()
                .map(member -> new TeamRoleInfo(member.getTeamId(),
                        teamNames.getOrDefault(member.getTeamId(), "未知团队"), member.getRole()))
                .toList();
    }

    private Map<Long, String> teamNames(Set<Long> teamIds) {
        if (teamIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> names = new HashMap<>();
        for (Team team : teamMapper.selectBatchIds(teamIds)) {
            names.put(team.getId(), team.getName());
        }
        return names;
    }
}
