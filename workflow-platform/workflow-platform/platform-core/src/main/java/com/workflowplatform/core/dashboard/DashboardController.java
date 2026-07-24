package com.workflowplatform.core.dashboard;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.dashboard.dto.DashboardOverviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the real-time overview dashboard (UC-53).
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "APIs for the real-time platform health overview")
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Get dashboard overview", description = "UC-53: running instance count, open incidents, job throughput, top failing processes, sync consumer lag")
    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<DashboardOverviewResponse>> overview(
            @RequestHeader("X-Environment") String environment) {
        DashboardOverviewResponse response = dashboardService.getOverview(environment);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
