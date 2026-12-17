package com.bugflow.module.issue.dto;

import com.bugflow.common.enums.IssueStatus;
import com.bugflow.common.enums.Priority;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicateResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class IssueDtos {

    private IssueDtos() {
    }

    public record IssueSummary(
            Long id,
            String issueNo,
            String title,
            IssueStatus status,
            String statusLabel,
            Priority priority,
            String priorityLabel,
            String category,
            Long creatorId,
            String creatorName,
            Long assigneeId,
            String assigneeName,
            LocalDateTime createdAt,
            boolean favorite
    ) {
    }

    public record ActionView(
            String action,
            String label,
            IssueStatus targetStatus,
            String targetStatusLabel,
            boolean danger
    ) {
    }

    public record LogView(
            Long id,
            LocalDateTime time,
            Long operatorId,
            String operatorName,
            String operatorRole,
            String operatorRoleLabel,
            String action,
            IssueStatus fromStatus,
            String fromStatusLabel,
            IssueStatus toStatus,
            String toStatusLabel,
            String note
    ) {
    }

    public record IssueDetail(
            Long id,
            String issueNo,
            Long projectId,
            String projectName,
            Long versionId,
            String versionName,
            String title,
            String description,
            IssueStatus status,
            String statusLabel,
            Priority priority,
            String priorityLabel,
            String category,
            Long creatorId,
            String creatorName,
            Long assigneeId,
            String assigneeName,
            LocalDateTime createdAt,
            boolean favorite,
            List<ActionView> availableActions,
            List<LogView> logs
    ) {
    }

    public record CreateIssueRequest(
            @NotNull(message = "请指定项目")
            Long projectId,
            @NotNull(message = "请指定版本")
            Long versionId,
            @NotBlank(message = "请填写标题")
            @Size(max = 80, message = "标题不能超过 80 个字符")
            String title,
            @NotBlank(message = "请填写描述")
            @Size(min = 8, max = 4000, message = "描述至少 8 个字符，最多 4000 个字符")
            String description,
            Priority priority,
            String category,
            /** 查重命中后用户在前端确认“忽略并提交”时传 true。 */
            boolean confirmDuplicate
    ) {
    }

    public record CreateIssueResult(
            boolean created,
            IssueDetail issue,
            DuplicateResponse duplicateCheck
    ) {
    }

    public record TransitionRequest(
            @NotBlank(message = "请指定要执行的操作")
            String action,
            @Size(max = 500, message = "备注不能超过 500 个字符")
            String note
    ) {
    }

    public record FavoriteRequest(
            @NotNull(message = "请指定收藏状态")
            Boolean favorite
    ) {
    }
}
