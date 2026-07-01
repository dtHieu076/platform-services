package com.yourplatform.sdk.model.request;

import java.util.Map;

public class StartProcessInstanceRequest {
    private String processKey;
    private Map<String, Object> variables;
    private String businessKey;
    private String callerReference;

    public StartProcessInstanceRequest() {}

    public StartProcessInstanceRequest(String processKey, Map<String, Object> variables, String businessKey, String callerReference) {
        this.processKey = processKey;
        this.variables = variables;
        this.businessKey = businessKey;
        this.callerReference = callerReference;
    }

    public String getProcessKey() { return processKey; }
    public void setProcessKey(String processKey) { this.processKey = processKey; }
    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }
    public String getBusinessKey() { return businessKey; }
    public void setBusinessKey(String businessKey) { this.businessKey = businessKey; }
    public String getCallerReference() { return callerReference; }
    public void setCallerReference(String callerReference) { this.callerReference = callerReference; }
}
