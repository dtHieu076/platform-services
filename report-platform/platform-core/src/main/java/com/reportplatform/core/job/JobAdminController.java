package com.reportplatform.core.job;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.ForceCancelJobRequest;
import com.reportplatform.core.job.dto.JobSummaryResponse;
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
    public ResponseEntity<ApiResponse<PageResponse<JobSummaryResponse>>> listJobs(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String reportCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<JobSummaryResponse> response = jobQueryService.listJobs(tenantId, reportCode, status, from, to, page, pageSize);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/force-cancel")
    public ResponseEntity<ApiResponse<JobSummaryResponse>> forceCancelJob(
            @PathVariable UUID id,
            @Valid @RequestBody ForceCancelJobRequest request) {
        JobSummaryResponse response = jobService.forceCancelJob(id, request.getReason());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
