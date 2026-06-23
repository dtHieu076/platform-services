package com.reportplatform.core.dashboard;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.dashboard.dto.DashboardStatsResponse;
import com.reportplatform.core.dashboard.dto.DashboardSummaryResponse;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import com.reportplatform.core.job.entity.ReportJobEntity;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/dashboard-summary")
@RequiredArgsConstructor
public class DashboardController {

        @GetMapping
        @Operation(summary = "Dashboard")
        public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getDashboardSummary() {
                DashboardStatsResponse stats = DashboardStatsResponse.builder()
                                .totalJobsToday(134L)
                                .successRateToday(0.962)
                                .pendingDLQ(5L)
                                .activeTenantsCount(12L)
                                .avgRenderTimeMs(1250.0)
                                .byStatus(Arrays.asList(
                                                new DashboardStatsResponse.JobStatusSummaryDto("SUCCESS", 121L),
                                                new DashboardStatsResponse.JobStatusSummaryDto("FAILED", 4L),
                                                new DashboardStatsResponse.JobStatusSummaryDto("PENDING", 2L),
                                                new DashboardStatsResponse.JobStatusSummaryDto("PROCESSING", 5L),
                                                new DashboardStatsResponse.JobStatusSummaryDto("DEAD_LETTER", 2L)))
                                .build();

                JobSummaryResponse job1 = JobSummaryResponse.builder()
                                .reportRequestId(UUID.randomUUID())
                                .tenantId(UUID.randomUUID())
                                .reportCode("MONTHLY_SALES")
                                .status(ReportJobEntity.JobStatus.SUCCESS)
                                .build();

                JobSummaryResponse job2 = JobSummaryResponse.builder()
                                .reportRequestId(UUID.randomUUID())
                                .tenantId(UUID.randomUUID())
                                .reportCode("EMPLOYEE_LEAVE")
                                .status(ReportJobEntity.JobStatus.PROCESSING)
                                .build();

                DashboardSummaryResponse summary = DashboardSummaryResponse.builder()
                                .stats(stats)
                                .recentJobs(Arrays.asList(job1, job2))
                                .build();

                return ResponseEntity.ok(ApiResponse.success(summary));
        }
}
