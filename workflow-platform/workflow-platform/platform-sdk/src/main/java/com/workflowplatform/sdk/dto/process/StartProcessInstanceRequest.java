package com.workflowplatform.sdk.dto.process;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Request body for {@code POST /api/v1/process-instances} (US-072).
 *
 * <p>
 * {@link #getBusinessKey()} is stored as a Zeebe variable named
 * {@code businessKey} (per BR-012).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StartProcessInstanceRequest {

    private String processKey;
    private Integer processVersion;
    private Map<String, Object> variables;
    private String businessKey;
    private String callerReference;

    public StartProcessInstanceRequest() {
    }

    public StartProcessInstanceRequest(String processKey, Integer processVersion,
            Map<String, Object> variables, String businessKey,
            String callerReference) {
        this.processKey = processKey;
        this.processVersion = processVersion;
        this.variables = variables;
        this.businessKey = businessKey;
        this.callerReference = callerReference;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String processKey;
        private Integer processVersion;
        private Map<String, Object> variables;
        private String businessKey;
        private String callerReference;

        public Builder processKey(String v) {
            this.processKey = v;
            return this;
        }

        public Builder processVersion(Integer v) {
            this.processVersion = v;
            return this;
        }

        public Builder variables(Map<String, Object> v) {
            this.variables = v;
            return this;
        }

        public Builder businessKey(String v) {
            this.businessKey = v;
            return this;
        }

        public Builder callerReference(String v) {
            this.callerReference = v;
            return this;
        }

        public StartProcessInstanceRequest build() {
            return new StartProcessInstanceRequest(processKey, processVersion, variables,
                    businessKey, callerReference);
        }
    }

    public String getProcessKey() {
        return processKey;
    }

    public void setProcessKey(String processKey) {
        this.processKey = processKey;
    }

    public Integer getProcessVersion() {
        return processVersion;
    }

    public void setProcessVersion(Integer processVersion) {
        this.processVersion = processVersion;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }

    public String getBusinessKey() {
        return businessKey;
    }

    public void setBusinessKey(String businessKey) {
        this.businessKey = businessKey;
    }

    public String getCallerReference() {
        return callerReference;
    }

    public void setCallerReference(String callerReference) {
        this.callerReference = callerReference;
    }
}