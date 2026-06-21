package com.reportplatform.core.job;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.job.dto.CancelJobResponse;
import com.reportplatform.core.job.dto.DownloadUrlResponse;
import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.job.dto.GenerateReportResponse;
import com.reportplatform.core.job.dto.JobStatusResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<GenerateReportResponse>> generateReport(
            @Valid @RequestBody GenerateReportRequest request) {
        GenerateReportResponse response = jobService.generateReport(request);
        HttpStatus status = response.getStatus() == null ? HttpStatus.OK : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).body(ApiResponse.success(response));
    }

    @GetMapping("/jobs/{reportRequestId}")
    public ResponseEntity<ApiResponse<JobStatusResponse>> getJobStatus(
            @PathVariable UUID reportRequestId) {
        JobStatusResponse response = jobService.getJobStatus(reportRequestId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/jobs/{reportRequestId}/cancel")
    public ResponseEntity<ApiResponse<CancelJobResponse>> cancelJob(
            @PathVariable UUID reportRequestId) {
        CancelJobResponse response = jobService.cancelJob(reportRequestId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/jobs/{reportRequestId}/download-url")
    public ResponseEntity<ApiResponse<DownloadUrlResponse>> refreshDownloadUrl(
            @PathVariable UUID reportRequestId) {
        DownloadUrlResponse response = jobService.refreshDownloadUrl(reportRequestId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
