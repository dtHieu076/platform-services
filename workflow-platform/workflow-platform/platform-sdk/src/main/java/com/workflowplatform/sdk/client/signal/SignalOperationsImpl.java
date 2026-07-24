package com.workflowplatform.sdk.client.signal;

import com.workflowplatform.sdk.dto.signal.BroadcastSignalRequest;
import com.workflowplatform.sdk.dto.signal.BroadcastSignalResponse;
import com.workflowplatform.sdk.transport.HttpClient;

import java.util.Objects;

final class SignalOperationsImpl implements SignalOperations {

    private final HttpClient http;

    SignalOperationsImpl(HttpClient http) {
        this.http = Objects.requireNonNull(http, "http must not be null");
    }

    @Override
    public BroadcastSignalResponse broadcast(BroadcastSignalRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("request.name must not be blank");
        }
        return http.post("/signals/broadcast", request, BroadcastSignalResponse.class);
    }
}