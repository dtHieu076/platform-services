package com.workflowplatform.core.jobgateway.interfaces.rest;

import com.workflowplatform.core.jobgateway.application.port.in.CompleteJobUseCase;
import com.workflowplatform.core.jobgateway.application.port.in.FailJobUseCase;
import com.workflowplatform.core.jobgateway.application.port.in.FetchJobsUseCase;
import com.workflowplatform.core.jobgateway.application.port.in.HeartbeatUseCase;
import com.workflowplatform.core.jobgateway.application.port.in.RegisterWorkerUseCase;
import com.workflowplatform.core.jobgateway.application.port.in.ThrowBpmnErrorUseCase;
import com.workflowplatform.core.jobgateway.interfaces.rest.mapper.JobGatewayRestMapper;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.CompleteJobRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.FailJobRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.HeartbeatRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.RegisterWorkerRequest;
import com.workflowplatform.core.jobgateway.interfaces.rest.request.ThrowBpmnErrorRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sdk")
public class JobGatewayController {
    private final RegisterWorkerUseCase registerWorker;
    private final FetchJobsUseCase fetchJobs;
    private final CompleteJobUseCase completeJob;
    private final FailJobUseCase failJob;
    private final ThrowBpmnErrorUseCase throwBpmnError;
    private final HeartbeatUseCase heartbeat;
    private final JobGatewayRestMapper mapper;

    public JobGatewayController(RegisterWorkerUseCase registerWorker, FetchJobsUseCase fetchJobs,
            CompleteJobUseCase completeJob, FailJobUseCase failJob, ThrowBpmnErrorUseCase throwBpmnError,
            HeartbeatUseCase heartbeat, JobGatewayRestMapper mapper) {
        this.registerWorker = registerWorker;
        this.fetchJobs = fetchJobs;
        this.completeJob = completeJob;
        this.failJob = failJob;
        this.throwBpmnError = throwBpmnError;
        this.heartbeat = heartbeat;
        this.mapper = mapper;
    }

    @PostMapping("/workers/register")
    public ResponseEntity<?> registerWorker(@RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @RequestBody RegisterWorkerRequest request) {
        return ResponseEntity.ok(mapper.toResponse(registerWorker.execute(mapper.toCommand(apiKey, environment, request))));
    }

    @GetMapping("/jobs/fetch")
    public ResponseEntity<?> fetchJobs(@RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @RequestParam("workerId") String workerId,
            @RequestParam("topicNames") List<String> topicNames,
            @RequestParam(value = "maxJobs", required = false) Integer maxJobs,
            @RequestParam(value = "jobTimeoutMs", required = false) Long jobTimeoutMs,
            @RequestParam(value = "longPollMs", required = false) Long longPollMs) {
        return ResponseEntity.ok(mapper.toResponse(fetchJobs.execute(
                mapper.toFetchCommand(apiKey, environment, workerId, topicNames, maxJobs, jobTimeoutMs, longPollMs))));
    }

    @PostMapping("/jobs/{jobKey}/complete")
    public ResponseEntity<?> completeJob(@RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @PathVariable Long jobKey,
            @RequestBody CompleteJobRequest request) {
        return ResponseEntity.ok(mapper.toResponse(completeJob.execute(mapper.toCommand(apiKey, environment, jobKey, request))));
    }

    @PostMapping("/jobs/{jobKey}/fail")
    public ResponseEntity<?> failJob(@RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @PathVariable Long jobKey,
            @RequestBody FailJobRequest request) {
        return ResponseEntity.ok(mapper.toResponse(failJob.execute(mapper.toCommand(apiKey, environment, jobKey, request))));
    }

    @PostMapping("/jobs/{jobKey}/bpmn-error")
    public ResponseEntity<?> throwBpmnError(@RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @PathVariable Long jobKey,
            @RequestBody ThrowBpmnErrorRequest request) {
        return ResponseEntity.ok(mapper.toResponse(throwBpmnError.execute(mapper.toCommand(apiKey, environment, jobKey, request))));
    }

    @PostMapping("/heartbeat")
    public ResponseEntity<?> heartbeat(@RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Environment") String environment,
            @RequestBody HeartbeatRequest request) {
        return ResponseEntity.ok(mapper.toResponse(heartbeat.execute(mapper.toCommand(apiKey, environment, request))));
    }
}
