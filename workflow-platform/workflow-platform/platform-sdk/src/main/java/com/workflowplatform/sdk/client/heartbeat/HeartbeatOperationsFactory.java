package com.workflowplatform.sdk.client.heartbeat;

import com.workflowplatform.sdk.transport.HttpClient;

public final class HeartbeatOperationsFactory {

    private HeartbeatOperationsFactory() {
    }

    public static HeartbeatOperations create(HttpClient http) {
        return new HeartbeatOperationsImpl(http);
    }
}