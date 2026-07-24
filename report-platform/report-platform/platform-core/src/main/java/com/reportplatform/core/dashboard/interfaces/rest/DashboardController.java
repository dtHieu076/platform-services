package com.reportplatform.core.dashboard.interfaces.rest;

import com.reportplatform.core.dashboard.application.port.in.GetDashboardSummaryUseCase;
import com.reportplatform.core.dashboard.application.query.GetDashboardSummaryQuery;
import com.reportplatform.core.dashboard.application.view.DashboardSummaryView;
import com.reportplatform.core.dashboard.interfaces.rest.dto.response.DashboardSummaryResponse;
import com.reportplatform.core.dashboard.interfaces.rest.mapper.DashboardRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/**
 * §6 R6 — PACKAGE-PRIVATE.
 * Read-only BFF. Trả tổng quan job (+ tenant nếu toàn hệ thống).
 */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
class DashboardController {

    private final GetDashboardSummaryUseCase getDashboardSummaryUseCase;

    DashboardController(GetDashboardSummaryUseCase getDashboardSummaryUseCase) {
        this.getDashboardSummaryUseCase = getDashboardSummaryUseCase;
    }

    @GetMapping("/summary")
    ResponseEntity<ApiResponse<DashboardSummaryResponse>> summary(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toTime) {
        DashboardSummaryView v = getDashboardSummaryUseCase.execute(
                new GetDashboardSummaryQuery(tenantId, fromTime, toTime));
        return ResponseEntity.ok(ApiResponse.ok(DashboardRestMapper.toResponse(v)));
    }
}
