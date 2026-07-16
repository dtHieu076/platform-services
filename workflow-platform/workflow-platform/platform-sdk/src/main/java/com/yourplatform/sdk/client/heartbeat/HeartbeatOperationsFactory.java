package com.yourplatform.sdk.client.heartbeat;

import com.yourplatform.sdk.transport.HttpClient;

public final class HeartbeatOperationsFactory {

    private HeartbeatOperationsFactory() {
    }

    public static HeartbeatOperations create(HttpClient http) {
        return new HeartbeatOperationsImpl(http);
    }
}