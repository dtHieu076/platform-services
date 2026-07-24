package com.workflowplatform.sdk.dto.job;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Request body for {@code POST /api/v1/sdk/jobs/{jobKey}/fail} (US-046).
 *
 * <p>
 * {@link #getRetryBackoffMs()} is optional; when set, it is forwarded
 * to Zeebe's native {@code retryBackOff} (Zeebe 8.1+). When null, the
 * topic's default retry policy applies.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FailJobRequest {

    private String workerId;
    private String errorMessage;
    private String errorDetails;
    private Long retryBackoffMs;

    public FailJobRequest() {
    }

    public FailJobRequest(String workerId, String errorMessage, String errorDetails,
            Long retryBackoffMs) {
        this.workerId = workerId;
        this.errorMessage = errorMessage;
        this.errorDetails = errorDetails;
        this.retryBackoffMs = retryBackoffMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String workerId;
        private String errorMessage;
        private String errorDetails;
        private Long retryBackoffMs;

        public Builder workerId(String v) {
            this.workerId = v;
            return this;
        }

        public Builder errorMessage(String v) {
            this.errorMessage = v;
            return this;
        }

        public Builder errorDetails(String v) {
            this.errorDetails = v;
            return this;
        }

        public Builder retryBackoffMs(Long v) {
            this.retryBackoffMs = v;
            return this;
        }

        public FailJobRequest build() {
            return new FailJobRequest(workerId, errorMessage, errorDetails, retryBackoffMs);
        }
    }

    public String getWorkerId() {
        return workerId;
    }

    public void setWorkerId(String workerId) {
        this.workerId = workerId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getErrorDetails() {
        return errorDetails;
    }

    public void setErrorDetails(String errorDetails) {
        this.errorDetails = errorDetails;
    }

    public Long getRetryBackoffMs() {
        return retryBackoffMs;
    }

    public void setRetryBackoffMs(Long retryBackoffMs) {
        this.retryBackoffMs = retryBackoffMs;
    }
}