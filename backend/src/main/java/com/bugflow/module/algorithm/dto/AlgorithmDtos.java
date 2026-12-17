package com.bugflow.module.algorithm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AlgorithmDtos {

    private AlgorithmDtos() {
    }

    public record DetectDuplicateRequest(
            @NotNull(message = "请指定项目")
            Long projectId,
            @NotNull(message = "请指定版本")
            Long versionId,
            @NotBlank(message = "请填写工单标题")
            @Size(max = 80, message = "标题不能超过 80 个字符")
            String title,
            @Size(max = 4000, message = "描述不能超过 4000 个字符")
            String description
    ) {
    }

    public record ClassifyRequest(
            @NotBlank(message = "请填写工单标题")
            String title,
            @Size(max = 4000, message = "描述不能超过 4000 个字符")
            String description
    ) {
    }

    /** 传给 Python 服务的候选工单文本。 */
    public record IssueText(Long id, String issueNo, String title, String description) {
    }

    /** Python 查重服务入参。 */
    public record DuplicatePayload(double threshold, String title, String description,
                                   List<IssueText> candidates) {
    }

    /** Python 查重服务返回的单条命中。 */
    public record DuplicateHit(Long id, double similarity) {
    }

    public record DuplicateRawResponse(boolean duplicated, double threshold, List<DuplicateHit> candidates) {
    }

    public record ClassifyPayload(String title, String description) {
    }

    public record ClassifyRawResponse(String category, double confidence) {
    }

    /** 对前端暴露的相似工单。 */
    public record DuplicateCandidate(Long issueId, String issueNo, String title, String status,
                                     double similarity) {
    }

    public record DuplicateResponse(boolean duplicated, double threshold, List<DuplicateCandidate> candidates) {
    }

    public record ClassifyResponse(String category, double confidence, String source) {
    }
}
