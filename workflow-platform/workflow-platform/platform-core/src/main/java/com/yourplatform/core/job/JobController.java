package com.yourplatform.core.job;

import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.job.dto.JobResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for Zeebe Job shadow records (read/list side only).
 * Covers UC-24 (pending/locked jobs) and UC-32 (completed/failed job history).
 */
@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
@Tag(name = "Job", description = "APIs for querying Zeebe Job shadow records")
public class JobController {

    private final JobService jobService;

    @Operation(summary = "List jobs", description = "UC-24 / UC-32: list pending/locked jobs, or completed/failed job history depending on the status filter")
    @GetMapping
    public ResponseEntity<PageResponse<JobResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) UUID topicId,
            @RequestParam(required = false) String topicName,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) UUID processInstanceId,
            @RequestParam(required = false) UUID lockedByServiceId,
            @RequestParam(required = false) OffsetDateTime createdAfter,
            @RequestParam(required = false) OffsetDateTime createdBefore,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PageResponse<JobResponse> response = jobService.list(environment, page, pageSize, status, topicId, topicName,
                processDefinitionId, processInstanceId, lockedByServiceId, createdAfter, createdBefore, sortBy, sortDir);
        return ResponseEntity.ok(response);
    }
}
