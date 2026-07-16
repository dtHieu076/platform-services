package com.yourplatform.sdk.client.signal;

import com.yourplatform.sdk.dto.signal.BroadcastSignalRequest;
import com.yourplatform.sdk.dto.signal.BroadcastSignalResponse;
import com.yourplatform.sdk.transport.HttpClient;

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