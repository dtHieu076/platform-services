package com.workflowplatform.sdk.client.message;

import com.workflowplatform.sdk.dto.message.PublishMessageRequest;
import com.workflowplatform.sdk.dto.message.PublishMessageResponse;
import com.workflowplatform.sdk.transport.HttpClient;

import java.util.Objects;

final class MessageOperationsImpl implements MessageOperations {

    private final HttpClient http;

    MessageOperationsImpl(HttpClient http) {
        this.http = Objects.requireNonNull(http, "http must not be null");
    }

    @Override
    public PublishMessageResponse publish(PublishMessageRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("request.name must not be blank");
        }
        return http.post("/messages/publish", request, PublishMessageResponse.class);
    }
}