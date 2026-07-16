package com.yourplatform.sdk.client.heartbeat;

import com.yourplatform.sdk.dto.heartbeat.HeartbeatRequest;
import com.yourplatform.sdk.dto.heartbeat.HeartbeatResponse;
import com.yourplatform.sdk.transport.HttpClient;

import java.util.Objects;

final class HeartbeatOperationsImpl implements HeartbeatOperations {

    private final HttpClient http;

    HeartbeatOperationsImpl(HttpClient http) {
        this.http = Objects.requireNonNull(http, "http must not be null");
    }

    @Override
    public HeartbeatResponse send(HeartbeatRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getWorkerId() == null || request.getWorkerId().isBlank()) {
            throw new IllegalArgumentException("request.workerId must not be blank");
        }
        return http.post("/sdk/heartbeat", request, HeartbeatResponse.class);
    }
}