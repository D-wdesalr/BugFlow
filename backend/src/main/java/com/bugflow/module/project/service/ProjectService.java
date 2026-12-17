package com.bugflow.module.project.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bugflow.common.BizException;
import com.bugflow.common.PageResult;
import com.bugflow.common.enums.Role;
import com.bugflow.module.issue.entity.Issue;
import com.bugflow.module.issue.mapper.IssueMapper;
import com.bugflow.module.project.dto.ProjectDtos.CreateProjectRequest;
import com.bugflow.module.project.dto.ProjectDtos.CreateVersionRequest;
import com.bugflow.module.project.dto.ProjectDtos.ProjectDetail;
import com.bugflow.module.project.dto.ProjectDtos.ProjectSummary;
import com.bugflow.module.project.dto.ProjectDtos.VersionView;
import com.bugflow.module.project.entity.Project;
import com.bugflow.module.project.entity.Version;
import com.bugflow.module.project.mapper.ProjectMapper;
import com.bugflow.module.project.mapper.VersionMapper;
import com.bugflow.module.team.service.TeamService;
import com.bugflow.module.user.entity.User;
import com.bugflow.module.user.service.UserService;
import com.bugflow.security.CurrentUser;
import com.bugflow.security.TeamRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private static final Pattern VERSION_PATTERN = Pattern.compile("^v?\\d+(\\.\\d+){0,2}$", Pattern.CASE_INSENSITIVE);

    private final ProjectMapper projectMapper;
    private final VersionMapper versionMapper;
    private final TeamService teamService;
    private final UserService userService;
    private final IssueMapper issueMapper;
    private final TeamRoleService teamRoleService;

    public Project requireProject(Long id) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw BizException.notFound("项目不存在");
        }
        return project;
    }

    public Version requireVersion(Long id) {
        Version version = versionMapper.selectById(id);
        if (version == null) {
            throw BizException.notFound("版本不存在");
        }
        return version;
    }

    public PageResult<ProjectSummary> page(long page, long size, String keyword) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Project::getName, keyword)
                    .or().like(Project::getDescription, keyword));
        }
        wrapper.orderByDesc(Project::getCreatedAt);
        Page<Project> result = projectMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toSummary).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 登录后项目版本选择弹窗使用：当前用户实际参与的项目。
     */
    public List<ProjectSummary> myProjects() {
        List<Project> projects;
        if (teamRoleService.isAdmin(CurrentUser.id())) {
            projects = projectMapper.selectList(new LambdaQueryWrapper<Project>()
                    .orderByDesc(Project::getCreatedAt));
        } else {
            projects = projectMapper.selectByMember(CurrentUser.id());
        }
        return projects.stream().map(this::toSummary).toList();
    }

    public ProjectDetail detail(Long projectId) {
        Project project = requireProject(projectId);
        return new ProjectDetail(toSummary(project), versionsOf(projectId));
    }

    public List<VersionView> versionsOf(Long projectId) {
        requireProject(projectId);
        return versionMapper.selectList(new LambdaQueryWrapper<Version>()
                        .eq(Version::getProjectId, projectId)
                        .orderByDesc(Version::getCreatedAt))
                .stream().map(this::toVersionView).toList();
    }

    @Transactional
    public ProjectSummary create(CreateProjectRequest request) {
        String name = request.name().trim();
        if (projectMapper.selectCount(new LambdaQueryWrapper<Project>().eq(Project::getName, name)) > 0) {
            throw BizException.conflict("项目名称已存在");
        }
        User pm = userService.requireUser(request.pmUserId());
        if (!teamRoleService.hasAnyRoleAnywhere(pm.getId(), Role.PM, Role.ADMIN)) {
            throw BizException.badRequest("所选用户在任何团队中都不是项目经理或管理员");
        }
        if (!Boolean.TRUE.equals(pm.getActive())) {
            throw BizException.badRequest("所选项目经理已被禁用");
        }
        Project project = new Project();
        project.setName(name);
        project.setDescription(StringUtils.hasText(request.description()) ? request.description().trim() : "—");
        project.setPmUserId(pm.getId());
        projectMapper.insert(project);
        return toSummary(project);
    }

    @Transactional
    public VersionView createVersion(Long projectId, CreateVersionRequest request) {
        Project project = requireProject(projectId);
        String name = request.name().trim();
        if (!VERSION_PATTERN.matcher(name).matches()) {
            throw BizException.badRequest("版本号格式应为 v1.0 / v2.0 这类形式");
        }
        if (versionMapper.selectCount(new LambdaQueryWrapper<Version>()
                .eq(Version::getProjectId, projectId)
                .eq(Version::getName, name)) > 0) {
            throw BizException.conflict("该版本号已存在");
        }
        if (request.teamId() != null) {
            teamService.requireTeam(request.teamId());
        }

        Version version = new Version();
        version.setProjectId(project.getId());
        version.setName(name);
        version.setDescription(StringUtils.hasText(request.description()) ? request.description().trim() : "—");
        version.setTeamId(request.teamId());
        versionMapper.insert(version);
        return toVersionView(version);
    }

    public ProjectSummary toSummary(Project project) {
        long versionCount = versionMapper.selectCount(new LambdaQueryWrapper<Version>()
                .eq(Version::getProjectId, project.getId()));
        long issueCount = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, project.getId()));
        User pm = project.getPmUserId() == null ? null : userService.requireUser(project.getPmUserId());
        return new ProjectSummary(project.getId(), project.getName(), project.getDescription(),
                project.getPmUserId(), pm == null ? "—" : pm.getName(),
                versionCount, issueCount, project.getCreatedAt());
    }

    public VersionView toVersionView(Version version) {
        long issueCount = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getVersionId, version.getId()));
        return new VersionView(version.getId(), version.getProjectId(), version.getName(),
                version.getDescription(), version.getTeamId(), teamService.nameOf(version.getTeamId()),
                issueCount, version.getCreatedAt());
    }
}
