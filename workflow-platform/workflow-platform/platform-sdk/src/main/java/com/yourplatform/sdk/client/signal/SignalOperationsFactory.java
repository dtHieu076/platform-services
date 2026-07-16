package com.yourplatform.sdk.client.signal;

import com.yourplatform.sdk.transport.HttpClient;

public final class SignalOperationsFactory {

    private SignalOperationsFactory() {
    }

    public static SignalOperations create(HttpClient http) {
        return new SignalOperationsImpl(http);
    }
}