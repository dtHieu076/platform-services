package com.workflowplatform.sdk.client.job;

import com.workflowplatform.sdk.dto.job.CompleteJobRequest;
import com.workflowplatform.sdk.dto.job.CompleteJobResponse;
import com.workflowplatform.sdk.dto.job.FailJobRequest;
import com.workflowplatform.sdk.dto.job.FailJobResponse;
import com.workflowplatform.sdk.dto.job.FetchJobsRequest;
import com.workflowplatform.sdk.dto.job.FetchJobsResponse;
import com.workflowplatform.sdk.dto.job.ThrowBpmnErrorRequest;
import com.workflowplatform.sdk.dto.job.ThrowBpmnErrorResponse;
import com.workflowplatform.sdk.transport.HttpClient;
import com.workflowplatform.sdk.transport.LongPollingSupport;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

final class JobOperationsImpl implements JobOperations {

    private final HttpClient http;
    private final Duration longPollBaseTimeout;

    JobOperationsImpl(HttpClient http, Duration longPollBaseTimeout) {
        this.http = Objects.requireNonNull(http, "http must not be null");
        this.longPollBaseTimeout = Objects.requireNonNull(longPollBaseTimeout,
                "longPollBaseTimeout must not be null");
    }

    // -----------------------------------------------------------------
    // Fetch — the only GET in this module
    // -----------------------------------------------------------------

    @Override
    public FetchJobsResponse fetch(FetchJobsRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getWorkerId() == null || request.getWorkerId().isBlank()) {
            throw new IllegalArgumentException("request.workerId must not be blank");
        }
        if (request.getTopicNames() == null || request.getTopicNames().isEmpty()) {
            throw new IllegalArgumentException("request.topicNames must not be empty");
        }

        // Build query parameters. HttpRequestBuilder handles list-valued
        // params (topicNames → repeated entries) and drops null entries.
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("workerId", request.getWorkerId());
        query.put("topicNames", request.getTopicNames());
        query.put("maxJobs", request.getMaxJobs());
        query.put("jobTimeoutMs", request.getJobTimeoutMs());
        query.put("longPollMs", request.getLongPollMs());

        // Extend the HTTP timeout so the client doesn't abort while the
        // server is still holding the request open for long-polling.
        Long longPollMs = request.getLongPollMs() != null
                ? request.getLongPollMs().longValue()
                : null;
        Duration effectiveTimeout = LongPollingSupport.effectiveTimeout(
                longPollBaseTimeout, longPollMs);

        return http.get("/sdk/jobs/fetch", query, FetchJobsResponse.class, effectiveTimeout);
    }

    // -----------------------------------------------------------------
    // Complete / Fail / ThrowBpmnError — POSTs keyed by jobKey
    // -----------------------------------------------------------------

    @Override
    public CompleteJobResponse complete(long jobKey, CompleteJobRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getWorkerId() == null || request.getWorkerId().isBlank()) {
            throw new IllegalArgumentException("request.workerId must not be blank");
        }
        return http.post("/sdk/jobs/" + jobKey + "/complete", request, CompleteJobResponse.class);
    }

    @Override
    public FailJobResponse fail(long jobKey, FailJobRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getWorkerId() == null || request.getWorkerId().isBlank()) {
            throw new IllegalArgumentException("request.workerId must not be blank");
        }
        if (request.getErrorMessage() == null || request.getErrorMessage().isBlank()) {
            throw new IllegalArgumentException("request.errorMessage must not be blank");
        }
        return http.post("/sdk/jobs/" + jobKey + "/fail", request, FailJobResponse.class);
    }

    @Override
    public ThrowBpmnErrorResponse throwBpmnError(long jobKey, ThrowBpmnErrorRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getWorkerId() == null || request.getWorkerId().isBlank()) {
            throw new IllegalArgumentException("request.workerId must not be blank");
        }
        if (request.getErrorCode() == null || request.getErrorCode().isBlank()) {
            throw new IllegalArgumentException("request.errorCode must not be blank");
        }
        return http.post("/sdk/jobs/" + jobKey + "/bpmn-error", request, ThrowBpmnErrorResponse.class);
    }
}