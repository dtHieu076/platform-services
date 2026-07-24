package com.workflowplatform.sdk.client.message;

import com.workflowplatform.sdk.transport.HttpClient;

public final class MessageOperationsFactory {

    private MessageOperationsFactory() {
    }

    public static MessageOperations create(HttpClient http) {
        return new MessageOperationsImpl(http);
    }
}