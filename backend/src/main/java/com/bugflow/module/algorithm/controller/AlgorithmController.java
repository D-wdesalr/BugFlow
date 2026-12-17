package com.bugflow.module.algorithm.controller;

import com.bugflow.common.ApiResponse;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.ClassifyRequest;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.ClassifyResponse;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DetectDuplicateRequest;
import com.bugflow.module.algorithm.dto.AlgorithmDtos.DuplicateResponse;
import com.bugflow.module.algorithm.service.AlgorithmService;
import com.bugflow.security.TeamRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/algorithm")
@RequiredArgsConstructor
public class AlgorithmController {

    private final AlgorithmService algorithmService;
    private final TeamRoleService teamRoleService;

    /**
     * 提交工单前查重，相似度 >= 80% 视为重复。
     */
    @PostMapping("/detect-duplicate")
    public ApiResponse<DuplicateResponse> detectDuplicate(@Valid @RequestBody DetectDuplicateRequest request) {
        teamRoleService.requireVersionAccess(request.projectId(), request.versionId());
        return ApiResponse.ok(algorithmService.detectDuplicate(request.projectId(), request.versionId(),
                request.title(), request.description()));
    }

    /**
     * 工单分类，创建成功后由后端异步调用，也可单独查询。
     */
    @PostMapping("/classify")
    public ApiResponse<ClassifyResponse> classify(@Valid @RequestBody ClassifyRequest request) {
        return ApiResponse.ok(algorithmService.classify(request.title(), request.description()));
    }
}
