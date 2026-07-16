package com.yourplatform.sdk.client.process;

import com.yourplatform.sdk.transport.HttpClient;

public final class ProcessInstanceOperationsFactory {

    private ProcessInstanceOperationsFactory() {
    }

    public static ProcessInstanceOperations create(HttpClient http) {
        return new ProcessInstanceOperationsImpl(http);
    }
}