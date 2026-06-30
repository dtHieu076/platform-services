package com.workflow_platform.core.job;

import com.workflow_platform.core.job.dto.BackgroundJobResponse;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/background-jobs")
@RequiredArgsConstructor
@Tag(name = "Background Jobs", description = "Endpoints for polling and tracking asynchronous, long-running operational tasks")
public class BackgroundJobController {

    private final BackgroundJobService backgroundJobService;

    @GetMapping("/{id}")
    @Operation(summary = "Get Job Status", description = "Fetches execution progress, final payload result, and error details of an asynchronous background job.")
    public ApiResponse<BackgroundJobResponse> getJobStatus(@PathVariable UUID id) {
        return ApiResponse.success(backgroundJobService.getJobStatus(id));
    }
}