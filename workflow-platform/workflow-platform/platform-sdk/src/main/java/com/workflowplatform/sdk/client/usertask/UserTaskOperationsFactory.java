package com.workflowplatform.sdk.client.usertask;

import com.workflowplatform.sdk.transport.HttpClient;

public final class UserTaskOperationsFactory {

    private UserTaskOperationsFactory() {}

    public static UserTaskOperations create(HttpClient http) {
        return new UserTaskOperationsImpl(http);
    }
}