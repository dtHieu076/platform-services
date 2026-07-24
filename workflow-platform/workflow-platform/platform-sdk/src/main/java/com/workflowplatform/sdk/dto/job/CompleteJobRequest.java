package com.workflowplatform.sdk.dto.job;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Request body for {@code POST /api/v1/sdk/jobs/{jobKey}/complete} (US-045).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CompleteJobRequest {

    private String workerId;
    private Map<String, Object> variables;

    public CompleteJobRequest() {
    }

    public CompleteJobRequest(String workerId, Map<String, Object> variables) {
        this.workerId = workerId;
        this.variables = variables;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String workerId;
        private Map<String, Object> variables;

        public Builder workerId(String v) {
            this.workerId = v;
            return this;
        }

        public Builder variables(Map<String, Object> v) {
            this.variables = v;
            return this;
        }

        public CompleteJobRequest build() {
            return new CompleteJobRequest(workerId, variables);
        }
    }

    public String getWorkerId() {
        return workerId;
    }

    public void setWorkerId(String workerId) {
        this.workerId = workerId;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }
}