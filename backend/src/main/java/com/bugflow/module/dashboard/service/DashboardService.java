package com.bugflow.module.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bugflow.common.enums.IssueStatus;
import com.bugflow.module.dashboard.dto.DashboardDtos.Charts;
import com.bugflow.module.dashboard.dto.DashboardDtos.PersonalCompletion;
import com.bugflow.module.dashboard.dto.DashboardDtos.StatusCount;
import com.bugflow.module.dashboard.dto.DashboardDtos.Summary;
import com.bugflow.module.dashboard.dto.DashboardDtos.TrendPoint;
import com.bugflow.module.dashboard.dto.DashboardDtos.VersionCount;
import com.bugflow.module.issue.entity.Issue;
import com.bugflow.module.issue.mapper.IssueMapper;
import com.bugflow.module.project.entity.Version;
import com.bugflow.module.project.mapper.VersionMapper;
import com.bugflow.security.CurrentUser;
import com.bugflow.security.TeamRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("M/d");

    private final IssueMapper issueMapper;
    private final VersionMapper versionMapper;
    private final TeamRoleService teamRoleService;

    public Summary summary(Long projectId, Long versionId) {
        requireScope(projectId, versionId);
        long total = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getVersionId, versionId));
        long pending = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getVersionId, versionId)
                .in(Issue::getStatus, IssueStatus.NEW, IssueStatus.PROCESSING));
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        long todayNew = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getVersionId, versionId)
                .ge(Issue::getCreatedAt, todayStart)
                .lt(Issue::getCreatedAt, todayStart.plusDays(1)));
        long mineOpen = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getVersionId, versionId)
                .eq(Issue::getAssigneeId, CurrentUser.id())
                .ne(Issue::getStatus, IssueStatus.CLOSED));
        return new Summary(total, pending, todayNew, mineOpen);
    }

    public Charts charts(Long projectId, Long versionId) {
        requireScope(projectId, versionId);

        List<StatusCount> statusDistribution = new ArrayList<>();
        for (IssueStatus status : IssueStatus.values()) {
            long count = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                    .eq(Issue::getVersionId, versionId)
                    .eq(Issue::getStatus, status));
            statusDistribution.add(new StatusCount(status, status.getLabel(), count));
        }

        List<Version> versions = versionMapper.selectList(new LambdaQueryWrapper<Version>()
                .eq(Version::getProjectId, projectId)
                .orderByAsc(Version::getCreatedAt));
        List<VersionCount> versionCounts = versions.stream()
                .map(version -> new VersionCount(version.getId(), version.getName(),
                        issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                                .eq(Issue::getVersionId, version.getId())),
                        Objects.equals(version.getId(), versionId)))
                .toList();

        List<TrendPoint> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            LocalDateTime start = day.atStartOfDay();
            long count = issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                    .eq(Issue::getVersionId, versionId)
                    .ge(Issue::getCreatedAt, start)
                    .lt(Issue::getCreatedAt, start.plusDays(1)));
            trend.add(new TrendPoint(day.toString(), day.format(LABEL), count));
        }

        Long userId = CurrentUser.id();
        LambdaQueryWrapper<Issue> mineWrapper = new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, projectId)
                .and(w -> w.eq(Issue::getAssigneeId, userId).or().eq(Issue::getCreatorId, userId));
        long total = issueMapper.selectCount(mineWrapper);
        long done = total == 0 ? 0 : issueMapper.selectCount(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, projectId)
                .eq(Issue::getStatus, IssueStatus.CLOSED)
                .and(w -> w.eq(Issue::getAssigneeId, userId).or().eq(Issue::getCreatorId, userId)));
        long rate = total == 0 ? 0 : Math.round(done * 100.0 / total);

        return new Charts(statusDistribution, versionCounts, trend,
                new PersonalCompletion(done, total, rate));
    }

    private void requireScope(Long projectId, Long versionId) {
        teamRoleService.requireVersion(projectId, versionId);
        teamRoleService.requireVersionAccess(projectId, versionId);
    }
}
