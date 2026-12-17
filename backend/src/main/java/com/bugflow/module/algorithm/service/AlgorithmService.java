package com.bugflow.module.algorithm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bugflow.common.BizException;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.ClassifyPayload;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.ClassifyResponse;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicateCandidate;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicatePayload;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicateRawResponse;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicateResponse;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.IssueText;
import com.bugflow.module.issue.entity.Issue;
import com.bugflow.module.issue.mapper.IssueMapper;
import com.bugflow.module.project.entity.Version;
import com.bugflow.module.project.service.ProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlgorithmService {

    private static final int MAX_CANDIDATES = 10;
    /** 单次查重参与比较的历史工单上限，避免版本工单量过大时请求体失控。 */
    private static final int MAX_COMPARE_ISSUES = 2000;

    private final AlgorithmClient algorithmClient;
    private final IssueMapper issueMapper;
    private final ProjectService projectService;

    @Value("${algorithm.duplicate-threshold:0.8}")
    private double threshold;

    public DuplicateResponse detectDuplicate(Long projectId, Long versionId, String title, String description) {
        Version version = projectService.requireVersion(versionId);
        if (!Objects.equals(version.getProjectId(), projectId)) {
            throw BizException.badRequest("版本不属于该项目");
        }

        List<Issue> issues = issueMapper.selectList(new LambdaQueryWrapper<Issue>()
                .eq(Issue::getVersionId, versionId)
                .orderByDesc(Issue::getCreatedAt)
                .last("limit " + MAX_COMPARE_ISSUES));
        if (issues.isEmpty()) {
            return new DuplicateResponse(false, threshold, List.of());
        }

        Map<Long, Issue> issueMap = issues.stream()
                .collect(Collectors.toMap(Issue::getId, Function.identity(), (a, b) -> a));
        List<IssueText> texts = issues.stream()
                .map(issue -> new IssueText(issue.getId(), issue.getIssueNo(), issue.getTitle(), issue.getDescription()))
                .toList();

        List<DuplicateCandidate> candidates;
        try {
            DuplicateRawResponse raw = algorithmClient.detectDuplicate(
                    new DuplicatePayload(threshold, title, description, texts));
            candidates = raw.candidates() == null ? List.of() : raw.candidates().stream()
                    .map(hit -> toCandidate(issueMap.get(hit.id()), hit.similarity()))
                    .filter(Objects::nonNull)
                    .filter(candidate -> candidate.similarity() >= threshold)
                    .sorted(Comparator.comparingDouble(DuplicateCandidate::similarity).reversed())
                    .limit(MAX_CANDIDATES)
                    .toList();
        } catch (Exception ex) {
            log.warn("Python 查重服务调用失败，降级为本地算法：{}", ex.getMessage());
            candidates = localCandidates(title, description, texts, issueMap);
        }
        return new DuplicateResponse(!candidates.isEmpty(), threshold, candidates);
    }

    public ClassifyResponse classify(String title, String description) {
        try {
            var raw = algorithmClient.classify(new ClassifyPayload(title, description));
            double confidence = Math.max(0D, Math.min(1D, raw.confidence()));
            String category = raw.category() == null || raw.category().isBlank() ? "其他" : raw.category();
            return new ClassifyResponse(category, confidence, "python");
        } catch (Exception ex) {
            log.warn("Python 分类服务调用失败，降级为本地规则：{}", ex.getMessage());
            LocalClassifier.Classification classification = LocalClassifier.classify(title, description);
            return new ClassifyResponse(classification.category(), classification.confidence(), "local");
        }
    }

    private List<DuplicateCandidate> localCandidates(String title, String description,
                                                    List<IssueText> texts, Map<Long, Issue> issueMap) {
        List<DuplicateCandidate> candidates = new ArrayList<>();
        for (IssueText text : texts) {
            double score = TextSimilarity.issueSimilarity(title, description, text.title(), text.description());
            if (score >= threshold) {
                DuplicateCandidate candidate = toCandidate(issueMap.get(text.id()), score);
                if (candidate != null) {
                    candidates.add(candidate);
                }
            }
        }
        return candidates.stream()
                .sorted(Comparator.comparingDouble(DuplicateCandidate::similarity).reversed())
                .limit(MAX_CANDIDATES)
                .toList();
    }

    private DuplicateCandidate toCandidate(Issue issue, double similarity) {
        if (issue == null) {
            return null;
        }
        double rounded = Math.round(similarity * 10000D) / 10000D;
        return new DuplicateCandidate(issue.getId(), issue.getIssueNo(), issue.getTitle(),
                issue.getStatus().getLabel(), rounded);
    }
}
