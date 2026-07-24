package com.workflowplatform.sdk.dto.job;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Request body for {@code POST /api/v1/sdk/jobs/{jobKey}/bpmn-error} (US-047).
 *
 * <p>
 * {@code errorCode} must match an error code declared in the deployed
 * BPMN — the Platform rejects unknown codes (BR-019) so handlers cannot
 * create out-of-model flow paths.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ThrowBpmnErrorRequest {

    private String workerId;
    private String errorCode;
    private String errorMessage;
    private Map<String, Object> variables;

    public ThrowBpmnErrorRequest() {
    }

    public ThrowBpmnErrorRequest(String workerId, String errorCode, String errorMessage,
            Map<String, Object> variables) {
        this.workerId = workerId;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.variables = variables;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String workerId;
        private String errorCode;
        private String errorMessage;
        private Map<String, Object> variables;

        public Builder workerId(String v) {
            this.workerId = v;
            return this;
        }

        public Builder errorCode(String v) {
            this.errorCode = v;
            return this;
        }

        public Builder errorMessage(String v) {
            this.errorMessage = v;
            return this;
        }

        public Builder variables(Map<String, Object> v) {
            this.variables = v;
            return this;
        }

        public ThrowBpmnErrorRequest build() {
            return new ThrowBpmnErrorRequest(workerId, errorCode, errorMessage, variables);
        }
    }

    public String getWorkerId() {
        return workerId;
    }

    public void setWorkerId(String workerId) {
        this.workerId = workerId;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }
}