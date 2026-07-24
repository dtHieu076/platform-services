package com.workflowplatform.sdk.client.worker;

import com.workflowplatform.sdk.dto.worker.RegisterWorkerRequest;
import com.workflowplatform.sdk.dto.worker.RegisterWorkerResponse;
import com.workflowplatform.sdk.transport.HttpClient;

import java.util.Objects;

/**
 * Default HTTP-backed implementation of {@link WorkerOperations}.
 *
 * <p>
 * Package-private — the {@link WorkerOperations} interface is the
 * only surface exposed to callers of the SDK.
 */
final class WorkerOperationsImpl implements WorkerOperations {

    private final HttpClient http;

    WorkerOperationsImpl(HttpClient http) {
        this.http = Objects.requireNonNull(http, "http must not be null");
    }

    @Override
    public RegisterWorkerResponse register(RegisterWorkerRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getWorkerId() == null || request.getWorkerId().isBlank()) {
            throw new IllegalArgumentException("request.workerId must not be blank");
        }
        if (request.getTopicNames() == null || request.getTopicNames().isEmpty()) {
            throw new IllegalArgumentException("request.topicNames must not be empty");
        }
        return http.post("/sdk/workers/register", request, RegisterWorkerResponse.class);
    }
}