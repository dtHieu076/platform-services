package com.yourplatform.sdk.model.request;

import java.util.Map;

public class ThrowBpmnErrorRequest {
    private String workerId;
    private String errorCode;
    private String errorMessage;
    private Map<String, Object> variables;

    public ThrowBpmnErrorRequest() {}

    public ThrowBpmnErrorRequest(String workerId, String errorCode, String errorMessage, Map<String, Object> variables) {
        this.workerId = workerId;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.variables = variables;
    }

    public String getWorkerId() { return workerId; }
    public void setWorkerId(String workerId) { this.workerId = workerId; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }
}
