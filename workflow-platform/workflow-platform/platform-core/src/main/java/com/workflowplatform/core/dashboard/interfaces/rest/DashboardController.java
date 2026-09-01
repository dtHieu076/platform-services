package com.workflowplatform.core.dashboard.interfaces.rest;

import com.workflowplatform.core.dashboard.application.port.in.GetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.application.query.GetDashboardOverviewQuery;
import com.workflowplatform.core.dashboard.interfaces.rest.mapper.DashboardRestMapper;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "APIs for the real-time platform health overview")
public class DashboardController {
    private final GetDashboardOverviewUseCase overview;
    private final DashboardRestMapper mapper;

    public DashboardController(GetDashboardOverviewUseCase overview, DashboardRestMapper mapper) {
        this.overview = overview;
        this.mapper = mapper;
    }

    @Operation(summary = "Get dashboard overview", description = "UC-53: running instance count, open incidents, job throughput, top failing processes, sync consumer lag")
    @GetMapping("/overview")
    public ResponseEntity<ApiResponse> overview(@RequestHeader("X-Environment") String environment) {
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(overview.execute(new GetDashboardOverviewQuery(environment)))));
    }
}
