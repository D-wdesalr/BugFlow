package com.bugflow.module.dashboard.dto;

import com.bugflow.common.enums.IssueStatus;

import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record Summary(
            long total,
            long pending,
            long todayNew,
            long mineOpen
    ) {
    }

    public record StatusCount(
            IssueStatus status,
            String statusLabel,
            long count
    ) {
    }

    public record VersionCount(
            Long versionId,
            String name,
            long count,
            boolean current
    ) {
    }

    public record TrendPoint(
            String date,
            String label,
            long count
    ) {
    }

    public record PersonalCompletion(
            long done,
            long total,
            long rate
    ) {
    }

    public record Charts(
            List<StatusCount> statusDistribution,
            List<VersionCount> versionCounts,
            List<TrendPoint> trend7d,
            PersonalCompletion personalCompletion
    ) {
    }
}
