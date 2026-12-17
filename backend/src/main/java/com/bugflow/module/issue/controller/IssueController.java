package com.bugflow.module.issue.controller;

import com.bugflow.common.ApiResponse;
import com.bugflow.common.ErrorCode;
import com.bugflow.common.PageResult;
import com.bugflow.common.enums.IssueStatus;
import com.bugflow.common.enums.Priority;
import com.bugflow.module.issue.dto.IssueDtos.CreateIssueRequest;
import com.bugflow.module.issue.dto.IssueDtos.CreateIssueResult;
import com.bugflow.module.issue.dto.IssueDtos.FavoriteRequest;
import com.bugflow.module.issue.dto.IssueDtos.IssueDetail;
import com.bugflow.module.issue.dto.IssueDtos.IssueSummary;
import com.bugflow.module.issue.dto.IssueDtos.TransitionRequest;
import com.bugflow.module.issue.service.IssueService;
import com.bugflow.security.TeamRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/issues")
@RequiredArgsConstructor
public class IssueController {

    private final IssueService issueService;
    private final TeamRoleService teamRoleService;

    @GetMapping
    public ApiResponse<PageResult<IssueSummary>> list(
            @RequestParam Long projectId,
            @RequestParam Long versionId,
            @RequestParam(required = false) IssueStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(defaultValue = "all") String quick,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        teamRoleService.requireVersionAccess(projectId, versionId);
        return ApiResponse.ok(issueService.page(projectId, versionId, status, priority,
                quick, keyword, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<IssueDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(issueService.detail(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CreateIssueResult>> create(
            @Valid @RequestBody CreateIssueRequest request) {
        CreateIssueResult result = issueService.create(request);
        if (!result.created()) {
            String message = "发现 " + result.duplicateCheck().candidates().size()
                    + " 条相似工单，请确认后再次提交";
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiResponse<>(ErrorCode.DUPLICATE_ISSUE.getCode(), message, result));
        }
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @PutMapping("/{id}/transition")
    public ApiResponse<IssueDetail> transition(@PathVariable Long id,
                                               @Valid @RequestBody TransitionRequest request) {
        return ApiResponse.ok(issueService.transition(id, request.action(), request.note()));
    }

    @PutMapping("/{id}/favorite")
    public ApiResponse<Boolean> favorite(@PathVariable Long id,
                                         @Valid @RequestBody FavoriteRequest request) {
        return ApiResponse.ok(issueService.updateFavorite(id, request.favorite()));
    }
}
