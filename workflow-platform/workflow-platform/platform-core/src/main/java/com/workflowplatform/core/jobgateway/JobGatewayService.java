package com.workflowplatform.core.jobgateway;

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

import java.util.List;

/**
 * Service contract for the Client SDK Job Gateway (UC-59 -> UC-64).
 * Implementation wraps Zeebe ActivateJobsCommand / CompleteJobCommand /
 * FailJobCommand / ThrowErrorCommand / UpdateJobTimeoutCommand, and manages
 * the worker registry in Redis (TTL 60s) plus rate limiting.
 */
public interface JobGatewayService {

    // UC-59: register a worker for one or more topics, validated against service_topic_permissions
    RegisterWorkerResponse registerWorker(String apiKey, String environment, RegisterWorkerRequest request);

    // UC-60: fan-out ActivateJobsCommand (one call per topic) and return activated jobs
    FetchJobsResponse fetchJobs(String apiKey, String environment, String workerId, List<String> topicNames,
                                 Integer maxJobs, Long jobTimeoutMs, Long longPollMs);

    // UC-61: complete a job with output variables (JSON-plain, no type wrapper)
    CompleteJobResponse completeJob(String apiKey, String environment, Long jobKey, CompleteJobRequest request);

    // UC-62: report a technical failure and let Zeebe apply the retry/backoff policy
    FailJobResponse failJob(String apiKey, String environment, Long jobKey, FailJobRequest request);

    // UC-63: throw a business BPMN error, errorCode must belong to the closed set declared in the BPMN
    ThrowBpmnErrorResponse throwBpmnError(String apiKey, String environment, Long jobKey, ThrowBpmnErrorRequest request);

    // UC-64: refresh worker TTL, update service heartbeat, and extend timeout for active jobs
    HeartbeatResponse heartbeat(String apiKey, String environment, HeartbeatRequest request);
}
