package com.workflowplatform.sdk.client.job;

import com.workflowplatform.sdk.transport.HttpClient;

import java.time.Duration;

public final class JobOperationsFactory {

    private JobOperationsFactory() {
    }

    public static JobOperations create(HttpClient http, Duration longPollBaseTimeout) {
        return new JobOperationsImpl(http, longPollBaseTimeout);
    }
}