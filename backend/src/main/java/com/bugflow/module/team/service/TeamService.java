package com.bugflow.module.team.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bugflow.common.BizException;
import com.bugflow.common.PageResult;
import com.bugflow.module.project.entity.Version;
import com.bugflow.module.project.mapper.VersionMapper;
import com.bugflow.module.team.dto.TeamDtos.AddMembersRequest;
import com.bugflow.module.team.dto.TeamDtos.CreateTeamRequest;
import com.bugflow.module.team.dto.TeamDtos.MemberView;
import com.bugflow.module.team.dto.TeamDtos.TeamDetail;
import com.bugflow.module.team.dto.TeamDtos.TeamSummary;
import com.bugflow.module.team.entity.Team;
import com.bugflow.module.team.entity.TeamMember;
import com.bugflow.module.team.mapper.TeamMapper;
import com.bugflow.module.team.mapper.TeamMemberMapper;
import com.bugflow.module.user.entity.User;
import com.bugflow.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final VersionMapper versionMapper;
    private final UserMapper userMapper;

    public Team requireTeam(Long id) {
        Team team = teamMapper.selectById(id);
        if (team == null) {
            throw BizException.notFound("团队不存在");
        }
        return team;
    }

    public String nameOf(Long teamId) {
        if (teamId == null) {
            return null;
        }
        Team team = teamMapper.selectById(teamId);
        return team == null ? null : team.getName();
    }

    public PageResult<TeamSummary> page(long page, long size, String keyword) {
        LambdaQueryWrapper<Team> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Team::getName, keyword)
                    .or().like(Team::getDescription, keyword));
        }
        wrapper.orderByDesc(Team::getCreatedAt);
        Page<Team> result = teamMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toSummary).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    public TeamDetail detail(Long id) {
        Team team = requireTeam(id);
        List<TeamMember> members = teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, id)
                .orderByAsc(TeamMember::getId));
        Map<Long, User> users = members.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(members.stream().map(TeamMember::getUserId).toList())
                .stream().collect(java.util.stream.Collectors.toMap(User::getId, u -> u));

        List<MemberView> memberViews = members.stream()
                .map(member -> {
                    User user = users.get(member.getUserId());
                    if (user == null) {
                        return null;
                    }
                    return new MemberView(user.getId(), user.getUsername(), user.getName(),
                            member.getRole(), member.getRole().getLabel(),
                            Boolean.TRUE.equals(user.getActive()));
                })
                .filter(java.util.Objects::nonNull)
                .toList();

        List<String> referencedVersions = versionMapper.selectList(new LambdaQueryWrapper<Version>()
                        .eq(Version::getTeamId, id))
                .stream().map(Version::getName).toList();

        return new TeamDetail(team.getId(), team.getName(), team.getDescription(), memberViews.size(),
                team.getCreatedAt(), referencedVersions, memberViews);
    }

    @Transactional
    public TeamSummary create(CreateTeamRequest request) {
        String name = request.name().trim();
        if (teamMapper.selectCount(new LambdaQueryWrapper<Team>().eq(Team::getName, name)) > 0) {
            throw BizException.conflict("团队名称已存在");
        }
        Team team = new Team();
        team.setName(name);
        team.setDescription(StringUtils.hasText(request.description()) ? request.description().trim() : "—");
        teamMapper.insert(team);
        return toSummary(team);
    }

    @Transactional
    public TeamDetail addMembers(Long teamId, AddMembersRequest request) {
        requireTeam(teamId);
        List<User> users = userMapper.selectBatchIds(request.userIds());
        if (users.size() != request.userIds().stream().distinct().count()) {
            throw BizException.badRequest("存在无效的用户");
        }
        for (User user : users) {
            if (!Boolean.TRUE.equals(user.getActive())) {
                throw BizException.badRequest("用户「" + user.getName() + "」已被禁用，不能加入团队");
            }
            long exists = teamMemberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                    .eq(TeamMember::getTeamId, teamId)
                    .eq(TeamMember::getUserId, user.getId()));
            if (exists > 0) {
                continue;
            }
            TeamMember member = new TeamMember();
            member.setTeamId(teamId);
            member.setUserId(user.getId());
            member.setRole(request.role());
            teamMemberMapper.insert(member);
        }
        return detail(teamId);
    }

    @Transactional
    public TeamDetail updateMemberRole(Long teamId, Long userId, com.bugflow.common.enums.Role role) {
        TeamMember member = teamMemberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId)
                .last("limit 1"));
        if (member == null) {
            throw BizException.notFound("该用户不在团队中");
        }
        member.setRole(role);
        teamMemberMapper.updateById(member);
        return detail(teamId);
    }

    @Transactional
    public TeamDetail removeMember(Long teamId, Long userId) {
        requireTeam(teamId);
        int deleted = teamMemberMapper.delete(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId));
        if (deleted == 0) {
            throw BizException.notFound("该用户不在团队中");
        }
        return detail(teamId);
    }

    private TeamSummary toSummary(Team team) {
        long memberCount = teamMemberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, team.getId()));
        long versionCount = versionMapper.selectCount(new LambdaQueryWrapper<Version>()
                .eq(Version::getTeamId, team.getId()));
        return new TeamSummary(team.getId(), team.getName(), team.getDescription(),
                memberCount, versionCount, team.getCreatedAt());
    }
}
