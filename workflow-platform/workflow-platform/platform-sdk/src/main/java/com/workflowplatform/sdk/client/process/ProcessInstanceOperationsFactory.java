package com.workflowplatform.sdk.client.process;

import com.workflowplatform.sdk.transport.HttpClient;

public final class ProcessInstanceOperationsFactory {

    private ProcessInstanceOperationsFactory() {
    }

    public static ProcessInstanceOperations create(HttpClient http) {
        return new ProcessInstanceOperationsImpl(http);
    }
}