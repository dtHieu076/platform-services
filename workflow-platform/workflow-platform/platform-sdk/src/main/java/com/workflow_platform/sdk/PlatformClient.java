package com.workflow_platform.sdk;

import com.workflow_platform.sdk.config.PlatformConfig;
import com.workflow_platform.sdk.internal.HttpClient;
import com.workflow_platform.sdk.model.request.DeployProcessRequest;
import com.workflow_platform.sdk.model.request.StartProcessInstanceRequest;
import com.workflow_platform.sdk.model.response.ProcessDefinitionResponse;
import com.workflow_platform.sdk.model.response.ProcessInstanceResponse;

public final class PlatformClient {
    private final PlatformConfig config;
    private final HttpClient httpClient;

    public PlatformClient(PlatformConfig config) {
        this.config = config;
        this.httpClient = new HttpClient(config);
    }

    public ProcessInstanceResponse startProcessInstance(StartProcessInstanceRequest request) {
        return httpClient.post("/process-instances", request, ProcessInstanceResponse.class);
    }

    public ProcessDefinitionResponse deployProcess(DeployProcessRequest request) {
        return httpClient.post("/process-definitions/deploy", request, ProcessDefinitionResponse.class);
    }
}
