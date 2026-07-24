package com.reportplatform.core.job.interfaces.rest;

import com.reportplatform.core.job.application.port.in.GetDownloadUrlUseCase;
import com.reportplatform.core.job.application.port.in.GetJobStatusUseCase;
import com.reportplatform.core.job.application.port.in.SubmitReportUseCase;
import com.reportplatform.core.job.application.query.GetDownloadUrlQuery;
import com.reportplatform.core.job.application.query.GetJobStatusQuery;
import com.reportplatform.core.job.application.view.DownloadUrlView;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.application.view.SubmitResultView;
import com.reportplatform.core.job.interfaces.rest.dto.request.SubmitReportRequest;
import com.reportplatform.core.job.interfaces.rest.dto.response.DownloadUrlResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.JobStatusResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.SubmitResultResponse;
import com.reportplatform.core.job.interfaces.rest.mapper.JobRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * §6 R6 — PACKAGE-PRIVATE.
 * Consumer-facing: submit report + poll status + get download URL.
 * Authenticate bằng Consumer API key (filter ở platform/security).
 */
@RestController
@RequestMapping("/api/v1/reports")
class JobController {

    private final SubmitReportUseCase submitReportUseCase;
    private final GetJobStatusUseCase getJobStatusUseCase;
    private final GetDownloadUrlUseCase getDownloadUrlUseCase;

    JobController(SubmitReportUseCase submitReportUseCase,
                  GetJobStatusUseCase getJobStatusUseCase,
                  GetDownloadUrlUseCase getDownloadUrlUseCase) {
        this.submitReportUseCase = submitReportUseCase;
        this.getJobStatusUseCase = getJobStatusUseCase;
        this.getDownloadUrlUseCase = getDownloadUrlUseCase;
    }

    @PostMapping
    ResponseEntity<ApiResponse<SubmitResultResponse>> submit(
            @Valid @RequestBody SubmitReportRequest req) {
        SubmitResultView v = submitReportUseCase.execute(JobRestMapper.toCommand(req));
        // SYNC completed → 200; ASYNC accepted → 202
        HttpStatus code = v.downloadUrl() != null ? HttpStatus.OK : HttpStatus.ACCEPTED;
        return ResponseEntity.status(code).body(ApiResponse.ok(JobRestMapper.toResponse(v)));
    }

    @GetMapping("/{jobId}")
    ResponseEntity<ApiResponse<JobStatusResponse>> getStatus(@PathVariable UUID jobId) {
        JobStatusView v = getJobStatusUseCase.execute(new GetJobStatusQuery(jobId));
        return ResponseEntity.ok(ApiResponse.ok(JobRestMapper.toResponse(v)));
    }

    @GetMapping("/{jobId}/download-url")
    ResponseEntity<ApiResponse<DownloadUrlResponse>> getDownloadUrl(@PathVariable UUID jobId) {
        DownloadUrlView v = getDownloadUrlUseCase.execute(new GetDownloadUrlQuery(jobId));
        return ResponseEntity.ok(ApiResponse.ok(JobRestMapper.toResponse(v)));
    }
}
