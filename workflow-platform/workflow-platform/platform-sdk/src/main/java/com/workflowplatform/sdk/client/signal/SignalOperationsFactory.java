package com.workflowplatform.sdk.client.signal;

import com.workflowplatform.sdk.transport.HttpClient;

public final class SignalOperationsFactory {

    private SignalOperationsFactory() {
    }

    public static SignalOperations create(HttpClient http) {
        return new SignalOperationsImpl(http);
    }
}