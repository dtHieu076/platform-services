package com.yourplatform.core.backgroundjob;

import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.yourplatform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for polling generic background jobs.
 * Used by every API that returns 202 Accepted with a job_id: UC-10 (migrate),
 * UC-28 (bulk retry), UC-46 (config restore) and UC-58 (report export).
 */
@RestController
@RequestMapping("/api/v1/background-jobs")
@RequiredArgsConstructor
@Tag(name = "Background Job", description = "APIs for polling the status of asynchronous background jobs")
public class BackgroundJobController {

    private final BackgroundJobService backgroundJobService;

    @Operation(summary = "Get background job status", description = "Poll the status/result of an async job (queued/running/completed/failed)")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BackgroundJobResponse>> getById(@PathVariable UUID id) {
        BackgroundJobResponse response = backgroundJobService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
