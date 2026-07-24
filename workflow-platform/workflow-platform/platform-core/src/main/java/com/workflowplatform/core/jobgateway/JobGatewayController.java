package com.workflowplatform.core.jobgateway;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.jobgateway.dto.CompleteJobRequest;
import com.workflowplatform.core.jobgateway.dto.CompleteJobResponse;
import com.workflowplatform.core.jobgateway.dto.FailJobRequest;
import com.workflowplatform.core.jobgateway.dto.FailJobResponse;
import com.workflowplatform.core.jobgateway.dto.FetchJobsResponse;
import com.workflowplatform.core.jobgateway.dto.HeartbeatRequest;
import com.workflowplatform.core.jobgateway.dto.HeartbeatResponse;
import com.workflowplatform.core.jobgateway.dto.RegisterWorkerRequest;
import com.workflowplatform.core.jobgateway.dto.RegisterWorkerResponse;
import com.workflowplatform.core.jobgateway.dto.ThrowBpmnErrorRequest;
import com.workflowplatform.core.jobgateway.dto.ThrowBpmnErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposed to satellite services through the Client SDK.
 * Covers UC-59 -> UC-64 (worker registration, job
 * fetch/complete/fail/bpmn-error, heartbeat).
 * Authenticated exclusively via X-Api-Key, never rendered on AdminUI.
 */
@RestController
@RequestMapping("/api/v1/sdk")
@RequiredArgsConstructor
@Tag(name = "Client SDK", description = "APIs consumed by satellite services via the Client SDK (X-Api-Key auth)")
public class JobGatewayController {

    private final JobGatewayService jobGatewayService;

    @Operation(summary = "Register a worker", description = "UC-59: register a worker instance to listen to one or more job types (topics)")
    @PostMapping("/workers/register")
    public ResponseEntity<ApiResponse<RegisterWorkerResponse>> registerWorker(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody RegisterWorkerRequest request) {
        RegisterWorkerResponse response = jobGatewayService.registerWorker(apiKey, environment, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Fetch jobs", description = "UC-60: activate and fetch jobs for the requested topics, supports long-polling")
    @GetMapping("/jobs/fetch")
    public ResponseEntity<ApiResponse<FetchJobsResponse>> fetchJobs(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "workerId") String workerId,
            @RequestParam(value = "topicNames") List<String> topicNames,
            @RequestParam(value = "maxJobs", required = false) Integer maxJobs,
            @RequestParam(value = "jobTimeoutMs", required = false) Long jobTimeoutMs,
            @RequestParam(value = "longPollMs", required = false) Long longPollMs) {
        FetchJobsResponse response = jobGatewayService.fetchJobs(apiKey, environment, workerId, topicNames, maxJobs,
                jobTimeoutMs, longPollMs);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Complete a job", description = "UC-61: report a job as successfully completed with output variables")
    @PostMapping("/jobs/{jobKey}/complete")
    public ResponseEntity<ApiResponse<CompleteJobResponse>> completeJob(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @PathVariable("jobKey") Long jobKey,
            @Valid @RequestBody CompleteJobRequest request) {
        CompleteJobResponse response = jobGatewayService.completeJob(apiKey, environment, jobKey, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Report a job failure", description = "UC-62: report a technical failure, engine applies the configured retry policy")
    @PostMapping("/jobs/{jobKey}/fail")
    public ResponseEntity<ApiResponse<FailJobResponse>> failJob(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @PathVariable("jobKey") Long jobKey,
            @Valid @RequestBody FailJobRequest request) {
        FailJobResponse response = jobGatewayService.failJob(apiKey, environment, jobKey, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Throw a BPMN error", description = "UC-63: throw a business error matching an Error Boundary Event defined in the BPMN")
    @PostMapping("/jobs/{jobKey}/bpmn-error")
    public ResponseEntity<ApiResponse<ThrowBpmnErrorResponse>> throwBpmnError(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @PathVariable("jobKey") Long jobKey,
            @Valid @RequestBody ThrowBpmnErrorRequest request) {
        ThrowBpmnErrorResponse response = jobGatewayService.throwBpmnError(apiKey, environment, jobKey, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Send worker heartbeat", description = "UC-64: keep the worker registration alive and extend timeout for active jobs")
    @PostMapping("/heartbeat")
    public ResponseEntity<ApiResponse<HeartbeatResponse>> heartbeat(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody HeartbeatRequest request) {
        HeartbeatResponse response = jobGatewayService.heartbeat(apiKey, environment, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}