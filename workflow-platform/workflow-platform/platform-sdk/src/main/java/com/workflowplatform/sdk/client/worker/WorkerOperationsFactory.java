package com.workflowplatform.sdk.client.worker;

import com.workflowplatform.sdk.transport.HttpClient;

/**
 * Factory that creates a default {@link WorkerOperations} bound to the
 * given HTTP client. Sits alongside the operations interface so the
 * implementation class can stay package-private while still being
 * constructible from the top-level {@code WorkflowPlatformClient}.
 */
public final class WorkerOperationsFactory {

    private WorkerOperationsFactory() {
    }

    public static WorkerOperations create(HttpClient http) {
        return new WorkerOperationsImpl(http);
    }
}