package com.reportplatform.core.job.controller;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.ForceCancelJobRequest;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import com.reportplatform.core.job.service.JobQueryService;
import com.reportplatform.core.job.service.JobService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/jobs")
@RequiredArgsConstructor
public class JobAdminController {

    private final JobQueryService jobQueryService;
    private final JobService jobService;

    @GetMapping
    @Operation(summary = "Tìm kiếm và thống kê lịch sử danh sách Job hỗ trợ lọc phân trang")
    public ResponseEntity<ApiResponse<PageResponse<JobSummaryResponse>>> listJobs(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String reportCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<JobSummaryResponse> response = jobQueryService.listJobs(tenantId, reportCode, status, from, to,
                page, pageSize);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/force-cancel")
    @Operation(summary = "Hủy cưỡng bức job (dành cho admin)")
    public ResponseEntity<ApiResponse<JobSummaryResponse>> forceCancelJob(
            @PathVariable UUID id,
            @Valid @RequestBody ForceCancelJobRequest request) {
        JobSummaryResponse response = jobService.forceCancelJob(id, request.getReason());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
