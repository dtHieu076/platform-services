package com.workflowplatform.core.job.interfaces.rest;

import com.workflowplatform.core.job.application.port.in.GetJobByIdUseCase;
import com.workflowplatform.core.job.application.port.in.ListJobsUseCase;
import com.workflowplatform.core.job.interfaces.rest.mapper.JobRestMapper;
import com.workflowplatform.core.job.interfaces.rest.request.ListJobsRequest;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobController {
    private final ListJobsUseCase listJobs;
    private final GetJobByIdUseCase getJobById;
    private final JobRestMapper mapper;

    public JobController(ListJobsUseCase listJobs, GetJobByIdUseCase getJobById, JobRestMapper mapper) {
        this.listJobs = listJobs;
        this.getJobById = getJobById;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<?> list(
        @RequestHeader("X-Environment") String environment,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int pageSize,
        @RequestParam(required = false) List<String> status,
        @RequestParam(required = false) UUID topicId,
        @RequestParam(required = false) String topicName,
        @RequestParam(required = false) UUID processDefinitionId,
        @RequestParam(required = false) UUID processInstanceId,
        @RequestParam(required = false) UUID lockedByServiceId,
        @RequestParam(required = false) Instant createdAfter,
        @RequestParam(required = false) Instant createdBefore,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir) {
        var request = new ListJobsRequest(page, pageSize, status, topicId, topicName, processDefinitionId, processInstanceId,
            lockedByServiceId, createdAfter, createdBefore, sortBy, sortDir);
        return ResponseEntity.ok(mapper.toResponse(listJobs.execute(mapper.toQuery(environment, request))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> detail(@RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(getJobById.execute(mapper.toQuery(environment, id)))));
    }
}
