package com.reportplatform.core.job.interfaces.rest;

import com.reportplatform.core.job.application.command.CancelJobCommand;
import com.reportplatform.core.job.application.command.RetryJobCommand;
import com.reportplatform.core.job.application.port.in.CancelJobUseCase;
import com.reportplatform.core.job.application.port.in.GetJobStatusUseCase;
import com.reportplatform.core.job.application.port.in.ListJobsUseCase;
import com.reportplatform.core.job.application.port.in.RetryJobUseCase;
import com.reportplatform.core.job.application.query.GetJobStatusQuery;
import com.reportplatform.core.job.application.query.ListJobsQuery;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.application.view.JobSummaryView;
import com.reportplatform.core.job.application.view.PageView;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.job.interfaces.rest.dto.request.CancelJobRequest;
import com.reportplatform.core.job.interfaces.rest.dto.response.JobStatusResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.JobSummaryResponse;
import com.reportplatform.core.job.interfaces.rest.mapper.JobRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/jobs")
class JobAdminController {

    private final ListJobsUseCase listJobsUseCase;
    private final GetJobStatusUseCase getJobStatusUseCase;
    private final CancelJobUseCase cancelJobUseCase;
    private final RetryJobUseCase retryJobUseCase;

    JobAdminController(ListJobsUseCase listJobsUseCase,
                       GetJobStatusUseCase getJobStatusUseCase,
                       CancelJobUseCase cancelJobUseCase,
                       RetryJobUseCase retryJobUseCase) {
        this.listJobsUseCase = listJobsUseCase;
        this.getJobStatusUseCase = getJobStatusUseCase;
        this.cancelJobUseCase = cancelJobUseCase;
        this.retryJobUseCase = retryJobUseCase;
    }

    @GetMapping("/{jobId}")
    ResponseEntity<ApiResponse<JobStatusResponse>> get(@PathVariable UUID jobId) {
        JobStatusView v = getJobStatusUseCase.execute(new GetJobStatusQuery(jobId));
        return ResponseEntity.ok(ApiResponse.ok(JobRestMapper.toResponse(v)));
    }

    @PostMapping("/{jobId}/cancel")
    ResponseEntity<ApiResponse<JobStatusResponse>> cancel(@PathVariable UUID jobId,
                                                          @Valid @RequestBody(required = false) CancelJobRequest req) {
        String reason = req == null ? null : req.reason();
        JobStatusView v = cancelJobUseCase.execute(new CancelJobCommand(jobId, reason));
        return ResponseEntity.ok(ApiResponse.ok(JobRestMapper.toResponse(v)));
    }

    @PostMapping("/{jobId}/retry")
    ResponseEntity<ApiResponse<JobStatusResponse>> retry(@PathVariable UUID jobId) {
        JobStatusView v = retryJobUseCase.execute(new RetryJobCommand(jobId));
        return ResponseEntity.ok(ApiResponse.ok(JobRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<JobSummaryResponse>>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) UUID consumerId,
            @RequestParam(required = false) UUID definitionId,
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<JobSummaryView> paged = listJobsUseCase.execute(new ListJobsQuery(
                tenantId, consumerId, definitionId, status, fromTime, toTime, page, pageSize));
        List<JobSummaryResponse> items = paged.items().stream()
                .map(JobRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
