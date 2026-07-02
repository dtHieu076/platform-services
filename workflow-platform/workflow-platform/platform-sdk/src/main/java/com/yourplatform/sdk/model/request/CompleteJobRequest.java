package com.yourplatform.sdk.model.request;

import java.util.Map;

public class CompleteJobRequest {
    private String workerId;
    private Map<String, Object> variables;

    public CompleteJobRequest() {}

    public CompleteJobRequest(String workerId, Map<String, Object> variables) {
        this.workerId = workerId;
        this.variables = variables;
    }

    public String getWorkerId() { return workerId; }
    public void setWorkerId(String workerId) { this.workerId = workerId; }
    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }
}
