package com.bugflow.module.issue.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bugflow.common.BizException;
import com.bugflow.common.ErrorCode;
import com.bugflow.common.PageResult;
import com.bugflow.common.enums.IssueAction;
import com.bugflow.common.enums.IssueStatus;
import com.bugflow.common.enums.Priority;
import com.bugflow.common.enums.Role;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicateResponse;
import com.bugflow.module.algorithm.service.AlgorithmService;
import com.bugflow.module.issue.dto.IssueDtos.ActionView;
import com.bugflow.module.issue.dto.IssueDtos.CreateIssueRequest;
import com.bugflow.module.issue.dto.IssueDtos.CreateIssueResult;
import com.bugflow.module.issue.dto.IssueDtos.IssueDetail;
import com.bugflow.module.issue.dto.IssueDtos.IssueSummary;
import com.bugflow.module.issue.dto.IssueDtos.LogView;
import com.bugflow.module.issue.entity.Favorite;
import com.bugflow.module.issue.entity.Issue;
import com.bugflow.module.issue.entity.IssueLog;
import com.bugflow.module.issue.mapper.FavoriteMapper;
import com.bugflow.module.issue.mapper.IssueLogMapper;
import com.bugflow.module.issue.mapper.IssueMapper;
import com.bugflow.module.project.entity.Project;
import com.bugflow.module.project.entity.Version;
import com.bugflow.module.project.mapper.ProjectMapper;
import com.bugflow.module.project.mapper.VersionMapper;
import com.bugflow.module.user.entity.User;
import com.bugflow.module.user.service.UserService;
import com.bugflow.security.CurrentUser;
import com.bugflow.security.TeamRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class IssueService {

    private static final String CATEGORY_PENDING = "算法标注中";

    private final IssueMapper issueMapper;
    private final IssueLogMapper issueLogMapper;
    private final FavoriteMapper favoriteMapper;
    private final ProjectMapper projectMapper;
    private final VersionMapper versionMapper;
    private final UserService userService;
    private final AlgorithmService algorithmService;
    private final IssueCategoryWorker categoryWorker;
    private final TeamRoleService teamRoleService;

    public Issue requireIssue(Long id) {
        Issue issue = issueMapper.selectById(id);
        if (issue == null) {
            throw BizException.notFound("工单不存在");
        }
        return issue;
    }

    public PageResult<IssueSummary> page(Long projectId, Long versionId, IssueStatus status,
                                         Priority priority, String quick, String keyword,
                                         long page, long size) {
        requireVersionOfProject(projectId, versionId);
        teamRoleService.requireVersionAccess(projectId, versionId);
        Long userId = CurrentUser.id();

        LambdaQueryWrapper<Issue> wrapper = new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, projectId)
                .eq(Issue::getVersionId, versionId);

        if (status != null) {
            wrapper.eq(Issue::getStatus, status);
        }
        if (priority != null) {
            wrapper.eq(Issue::getPriority, priority);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Issue::getTitle, keyword);
        }
        if (StringUtils.hasText(quick)) {
            switch (quick) {
                case "mine" -> wrapper.eq(Issue::getAssigneeId, userId);
                case "created" -> wrapper.eq(Issue::getCreatorId, userId);
                case "fav" -> wrapper.inSql(Issue::getId,
                        "SELECT issue_id FROM favorite WHERE user_id = " + userId);
                default -> {
                    // all：不追加条件
                }
            }
        }
        wrapper.orderByDesc(Issue::getCreatedAt).orderByDesc(Issue::getId);

        Page<Issue> result = issueMapper.selectPage(new Page<>(page, size), wrapper);
        List<Issue> records = result.getRecords();
        Map<Long, User> users = loadUsers(records);
        Set<Long> favorites = loadFavorites(userId, records);

        return PageResult.of(records.stream()
                .map(issue -> toSummary(issue, users, favorites))
                .toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public IssueDetail detail(Long id) {
        Issue issue = requireIssue(id);
        teamRoleService.requireVersionAccess(issue.getProjectId(), issue.getVersionId());
        Long userId = CurrentUser.id();
        Map<Long, User> users = loadUsers(List.of(issue));
        boolean favorite = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getIssueId, id)) > 0;

        Project project = projectMapper.selectById(issue.getProjectId());
        Version version = versionMapper.selectById(issue.getVersionId());

        List<IssueLog> logs = issueLogMapper.selectList(new LambdaQueryWrapper<IssueLog>()
                .eq(IssueLog::getIssueId, id)
                .orderByDesc(IssueLog::getCreatedAt)
                .orderByDesc(IssueLog::getId));
        Map<Long, User> logUsers = userService.mapByIds(logs.stream()
                .map(IssueLog::getOperatorId).filter(Objects::nonNull).toList());
        Map<Long, Role> logRoles = teamRoleService.rolesInTeamForUsers(
                version == null ? null : version.getTeamId(),
                logs.stream().map(IssueLog::getOperatorId).filter(Objects::nonNull).distinct().toList());

        return new IssueDetail(
                issue.getId(), issue.getIssueNo(),
                issue.getProjectId(), project == null ? "未知项目" : project.getName(),
                issue.getVersionId(), version == null ? "未知版本" : version.getName(),
                issue.getTitle(), issue.getDescription(),
                issue.getStatus(), issue.getStatus().getLabel(),
                issue.getPriority(), issue.getPriority().getLabel(),
                issue.getCategory(),
                issue.getCreatorId(), userService.displayName(users, issue.getCreatorId()),
                issue.getAssigneeId(), userService.displayName(users, issue.getAssigneeId()),
                issue.getCreatedAt(), favorite,
                availableActions(issue),
                logs.stream().map(log -> toLogView(log, logUsers, logRoles)).toList()
        );
    }

    @Transactional
    public CreateIssueResult create(CreateIssueRequest request) {
        Project project = projectMapper.selectById(request.projectId());
        if (project == null) {
            throw BizException.notFound("项目不存在");
        }
        requireVersionOfProject(request.projectId(), request.versionId());

        if (!teamRoleService.rolesOfVersion(request.projectId(), request.versionId())
                .contains(Role.TESTER)) {
            throw BizException.forbidden("只有该版本所属团队的测试人员可以提交工单");
        }

        DuplicateResponse duplicateCheck = algorithmService.detectDuplicate(request.projectId(),
                request.versionId(), request.title(), request.description());
        if (duplicateCheck.duplicated() && !request.confirmDuplicate()) {
            return new CreateIssueResult(false, null, duplicateCheck);
        }

        String category = StringUtils.hasText(request.category()) ? request.category().trim() : CATEGORY_PENDING;
        Priority priority = request.priority() == null ? Priority.MEDIUM : request.priority();

        Issue issue = insertWithSeqRetry(request, priority, category);

        IssueLog log = new IssueLog();
        log.setIssueId(issue.getId());
        log.setOperatorId(CurrentUser.id());
        log.setAction("创建了工单");
        log.setToStatus(IssueStatus.NEW);
        if (!duplicateCheck.candidates().isEmpty()) {
            log.setNote("提交前查重命中 " + duplicateCheck.candidates().size() + " 条相似工单，已确认忽略");
        }
        issueLogMapper.insert(log);

        if (CATEGORY_PENDING.equals(category)) {
            scheduleClassification(issue.getId(), issue.getTitle(), issue.getDescription());
        }
        return new CreateIssueResult(true, detail(issue.getId()), duplicateCheck);
    }

    @Transactional
    public IssueDetail transition(Long id, String actionName, String note) {
        Issue issue = requireIssue(id);
        IssueAction action;
        try {
            action = IssueAction.fromName(actionName);
        } catch (IllegalArgumentException ex) {
            throw BizException.badRequest(ex.getMessage());
        }
        if (issue.getStatus() != action.getFrom()) {
            throw BizException.conflict("工单当前状态为「" + issue.getStatus().getLabel()
                    + "」，不能执行「" + action.getLabel() + "」");
        }
        if (!hasRole(action, teamRoleService.rolesOfVersion(issue.getProjectId(), issue.getVersionId()))) {
            throw BizException.forbidden("您在该版本所属团队中的角色无权执行「" + action.getLabel() + "」");
        }

        IssueStatus from = issue.getStatus();
        issue.setStatus(action.getTo());
        if (action == IssueAction.ACCEPT) {
            issue.setAssigneeId(CurrentUser.id());
        }
        issueMapper.updateById(issue);

        IssueLog log = new IssueLog();
        log.setIssueId(issue.getId());
        log.setOperatorId(CurrentUser.id());
        log.setAction(action.getLabel());
        log.setFromStatus(from);
        log.setToStatus(action.getTo());
        log.setNote(StringUtils.hasText(note) ? note.trim() : null);
        issueLogMapper.insert(log);

        return detail(issue.getId());
    }

    @Transactional
    public boolean updateFavorite(Long id, boolean favorite) {
        Issue issue = requireIssue(id);
        teamRoleService.requireVersionAccess(issue.getProjectId(), issue.getVersionId());
        Long userId = CurrentUser.id();
        long exists = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getIssueId, id));
        if (favorite && exists == 0) {
            Favorite record = new Favorite();
            record.setUserId(userId);
            record.setIssueId(id);
            favoriteMapper.insert(record);
        } else if (!favorite && exists > 0) {
            favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                    .eq(Favorite::getUserId, userId)
                    .eq(Favorite::getIssueId, id));
        }
        return favorite;
    }

    private Issue insertWithSeqRetry(CreateIssueRequest request, Priority priority, String category) {
        String versionName = versionMapper.selectById(request.versionId()).getName();
        for (int attempt = 0; attempt < 3; attempt++) {
            Issue issue = new Issue();
            issue.setProjectId(request.projectId());
            issue.setVersionId(request.versionId());
            int seq = issueMapper.maxSeqNo(request.versionId()) + 1;
            issue.setSeqNo(seq);
            issue.setIssueNo(String.format("BUG-P%d-%s-%04d", request.projectId(),
                    versionName.toUpperCase(), seq));
            issue.setTitle(request.title().trim());
            issue.setDescription(request.description().trim());
            issue.setStatus(IssueStatus.NEW);
            issue.setPriority(priority);
            issue.setCategory(category);
            issue.setCreatorId(CurrentUser.id());
            try {
                issueMapper.insert(issue);
                return issue;
            } catch (DuplicateKeyException ex) {
                if (attempt == 2) {
                    throw new BizException(ErrorCode.CONFLICT, "工单编号生成冲突，请重试");
                }
            }
        }
        throw new BizException(ErrorCode.CONFLICT, "工单编号生成冲突，请重试");
    }

    /**
     * 分类需要读取已提交的工单，必须在事务提交后异步触发。
     */
    private void scheduleClassification(Long issueId, String title, String description) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    categoryWorker.classifyAsync(issueId, title, description);
                }
            });
        } else {
            categoryWorker.classifyAsync(issueId, title, description);
        }
    }

    private void requireVersionOfProject(Long projectId, Long versionId) {
        Version version = versionMapper.selectById(versionId);
        if (version == null) {
            throw BizException.notFound("版本不存在");
        }
        if (!Objects.equals(version.getProjectId(), projectId)) {
            throw BizException.badRequest("版本不属于该项目");
        }
    }

    private List<ActionView> availableActions(Issue issue) {
        Set<Role> roles = teamRoleService.rolesOfVersion(issue.getProjectId(), issue.getVersionId());
        List<ActionView> actions = new ArrayList<>();
        for (IssueAction action : IssueAction.values()) {
            if (action.getFrom() != issue.getStatus() || !hasRole(action, roles)) {
                continue;
            }
            boolean danger = action == IssueAction.NOT_BUG || action == IssueAction.RETEST_FAIL;
            actions.add(new ActionView(action.name(), action.getLabel(), action.getTo(),
                    action.getTo().getLabel(), danger));
        }
        return actions;
    }

    private boolean hasRole(IssueAction action, Set<Role> roles) {
        for (Role allowedRole : action.getAllowedRoles()) {
            if (roles.contains(allowedRole)) {
                return true;
            }
        }
        return false;
    }

    private Map<Long, User> loadUsers(List<Issue> issues) {
        List<Long> ids = issues.stream()
                .flatMap(issue -> Stream.of(issue.getCreatorId(), issue.getAssigneeId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return userService.mapByIds(ids);
    }

    private Set<Long> loadFavorites(Long userId, List<Issue> issues) {
        if (issues.isEmpty()) {
            return Collections.emptySet();
        }
        return favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .in(Favorite::getIssueId, issues.stream().map(Issue::getId).toList()))
                .stream().map(Favorite::getIssueId).collect(Collectors.toSet());
    }

    private IssueSummary toSummary(Issue issue, Map<Long, User> users, Set<Long> favorites) {
        return new IssueSummary(
                issue.getId(), issue.getIssueNo(), issue.getTitle(),
                issue.getStatus(), issue.getStatus().getLabel(),
                issue.getPriority(), issue.getPriority().getLabel(),
                issue.getCategory(),
                issue.getCreatorId(), userService.displayName(users, issue.getCreatorId()),
                issue.getAssigneeId(), userService.displayName(users, issue.getAssigneeId()),
                issue.getCreatedAt(), favorites.contains(issue.getId()));
    }

    private LogView toLogView(IssueLog log, Map<Long, User> users, Map<Long, Role> roles) {
        User operator = users.get(log.getOperatorId());
        Role role = roles.get(log.getOperatorId());
        return new LogView(
                log.getId(), log.getCreatedAt(), log.getOperatorId(),
                operator == null ? "未知用户" : operator.getName(),
                role == null ? null : role.name(),
                role == null ? null : role.getLabel(),
                log.getAction(),
                log.getFromStatus(), log.getFromStatus() == null ? null : log.getFromStatus().getLabel(),
                log.getToStatus(), log.getToStatus() == null ? null : log.getToStatus().getLabel(),
                log.getNote());
    }
}
