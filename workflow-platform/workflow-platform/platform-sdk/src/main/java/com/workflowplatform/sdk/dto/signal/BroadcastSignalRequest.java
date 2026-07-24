package com.workflowplatform.sdk.dto.signal;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Request body for {@code POST /api/v1/signals/broadcast} (US-074).
 *
 * <p>
 * <b>NOTE:</b> the backend endpoint is not yet implemented. When the
 * backend adds {@code SignalController.broadcast}, its request DTO MUST
 * match the field names/types below exactly.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BroadcastSignalRequest {

    private String name;
    private Map<String, Object> variables;

    public BroadcastSignalRequest() {
    }

    public BroadcastSignalRequest(String name, Map<String, Object> variables) {
        this.name = name;
        this.variables = variables;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String name;
        private Map<String, Object> variables;

        public Builder name(String v) {
            this.name = v;
            return this;
        }

        public Builder variables(Map<String, Object> v) {
            this.variables = v;
            return this;
        }

        public BroadcastSignalRequest build() {
            return new BroadcastSignalRequest(name, variables);
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }
}