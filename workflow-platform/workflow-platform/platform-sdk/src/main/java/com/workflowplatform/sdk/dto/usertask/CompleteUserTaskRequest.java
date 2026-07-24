package com.workflowplatform.sdk.dto.usertask;

import java.util.Map;

public class CompleteUserTaskRequest {
    private Map<String, Object> variables;
    private String action;

    public CompleteUserTaskRequest() {}

    public CompleteUserTaskRequest(Map<String, Object> variables, String action) {
        this.variables = variables;
        this.action = action;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public static final class Builder {
        private Map<String, Object> variables;
        private String action;

        public Builder variables(Map<String, Object> val) { this.variables = val; return this; }
        public Builder action(String val) { this.action = val; return this; }

        public CompleteUserTaskRequest build() {
            return new CompleteUserTaskRequest(variables, action);
        }
    }
}