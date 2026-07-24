package com.workflowplatform.sdk.client.process;

import com.workflowplatform.sdk.dto.process.CancelInstanceRequest;
import com.workflowplatform.sdk.dto.process.CancelInstanceResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceDetailResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceHistoryResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceResponse;
import com.workflowplatform.sdk.dto.process.StartProcessInstanceRequest;
import com.workflowplatform.sdk.transport.HttpClient;

import java.util.Objects;

final class ProcessInstanceOperationsImpl implements ProcessInstanceOperations {

    private final HttpClient http;

    ProcessInstanceOperationsImpl(HttpClient http) {
        this.http = Objects.requireNonNull(http, "http must not be null");
    }

    @Override
    public ProcessInstanceResponse start(StartProcessInstanceRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.getProcessKey() == null || request.getProcessKey().isBlank()) {
            throw new IllegalArgumentException("request.processKey must not be blank");
        }
        return http.post("/process-instances", request, ProcessInstanceResponse.class);
    }

    @Override
    public ProcessInstanceDetailResponse get(String instanceId) {
        if (instanceId == null || instanceId.isBlank()) {
            throw new IllegalArgumentException("instanceId must not be blank");
        }
        return http.get("/process-instances/" + instanceId, null,
                ProcessInstanceDetailResponse.class);
    }

    @Override
    public CancelInstanceResponse cancel(String instanceId, CancelInstanceRequest request) {
        if (instanceId == null || instanceId.isBlank()) {
            throw new IllegalArgumentException("instanceId must not be blank");
        }
        Objects.requireNonNull(request, "request must not be null");
        if (request.getReason() == null || request.getReason().isBlank()) {
            throw new IllegalArgumentException("request.reason must not be blank");
        }
        // The backend endpoint is /process-instances/{id}/terminate,
        // not /cancel — matching the existing ProcessInstanceController.
        return http.post("/process-instances/" + instanceId + "/terminate",
                request, CancelInstanceResponse.class);
    }
    
    @Override
    public String getBpmnXml(String instanceId) {
        if (instanceId == null || instanceId.isBlank()) {
            throw new IllegalArgumentException("instanceId must not be blank");
        }
        return http.get("/process-instances/" + instanceId + "/bpmn", null, String.class);
    }

    @Override
    public ProcessInstanceHistoryResponse getHistory(String instanceId) {
        if (instanceId == null || instanceId.isBlank()) {
            throw new IllegalArgumentException("instanceId must not be blank");
        }
        return http.get("/process-instances/" + instanceId + "/history", null, ProcessInstanceHistoryResponse.class);
    }
}