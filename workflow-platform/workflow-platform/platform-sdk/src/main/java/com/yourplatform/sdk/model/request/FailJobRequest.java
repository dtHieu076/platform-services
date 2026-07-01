package com.yourplatform.sdk.model.request;

public class FailJobRequest {
    private String workerId;
    private String errorMessage;
    private String errorDetails;
    private Long retryBackoffMs;

    public FailJobRequest() {}

    public FailJobRequest(String workerId, String errorMessage, String errorDetails, Long retryBackoffMs) {
        this.workerId = workerId;
        this.errorMessage = errorMessage;
        this.errorDetails = errorDetails;
        this.retryBackoffMs = retryBackoffMs;
    }

    public String getWorkerId() { return workerId; }
    public void setWorkerId(String workerId) { this.workerId = workerId; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getErrorDetails() { return errorDetails; }
    public void setErrorDetails(String errorDetails) { this.errorDetails = errorDetails; }
    public Long getRetryBackoffMs() { return retryBackoffMs; }
    public void setRetryBackoffMs(Long retryBackoffMs) { this.retryBackoffMs = retryBackoffMs; }
}
