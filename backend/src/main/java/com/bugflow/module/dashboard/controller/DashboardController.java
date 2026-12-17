package com.bugflow.module.dashboard.controller;

import com.bugflow.common.ApiResponse;
import com.bugflow.module.dashboard.dto.DashboardDtos.Charts;
import com.bugflow.module.dashboard.dto.DashboardDtos.Summary;
import com.bugflow.module.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    public ApiResponse<Summary> summary(@RequestParam Long projectId, @RequestParam Long versionId) {
        return ApiResponse.ok(dashboardService.summary(projectId, versionId));
    }

    @GetMapping("/charts")
    public ApiResponse<Charts> charts(@RequestParam Long projectId, @RequestParam Long versionId) {
        return ApiResponse.ok(dashboardService.charts(projectId, versionId));
    }
}
