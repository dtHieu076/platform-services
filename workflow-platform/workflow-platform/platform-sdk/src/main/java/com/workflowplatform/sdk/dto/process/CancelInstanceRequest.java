package com.workflowplatform.sdk.dto.process;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Request body for {@code POST /api/v1/process-instances/{id}/terminate}
 * (US-075).
 *
 * <p>
 * {@code reason} is mandatory (validated client-side by the SDK's
 * ProcessInstance operations impl before sending).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CancelInstanceRequest {

    private String reason;
    private Boolean notifyActiveWorkers;

    public CancelInstanceRequest() {
    }

    public CancelInstanceRequest(String reason, Boolean notifyActiveWorkers) {
        this.reason = reason;
        this.notifyActiveWorkers = notifyActiveWorkers;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String reason;
        private Boolean notifyActiveWorkers;

        public Builder reason(String v) {
            this.reason = v;
            return this;
        }

        public Builder notifyActiveWorkers(Boolean v) {
            this.notifyActiveWorkers = v;
            return this;
        }

        public CancelInstanceRequest build() {
            return new CancelInstanceRequest(reason, notifyActiveWorkers);
        }
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Boolean getNotifyActiveWorkers() {
        return notifyActiveWorkers;
    }

    public void setNotifyActiveWorkers(Boolean notifyActiveWorkers) {
        this.notifyActiveWorkers = notifyActiveWorkers;
    }
}