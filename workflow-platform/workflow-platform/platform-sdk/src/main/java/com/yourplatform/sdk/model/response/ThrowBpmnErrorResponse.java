package com.yourplatform.sdk.model.response;

import java.time.OffsetDateTime;

public class ThrowBpmnErrorResponse {
    private Long jobKey;
    private String status;
    private String errorCode;
    private OffsetDateTime thrownAt;

    public ThrowBpmnErrorResponse() {}

    public Long getJobKey() { return jobKey; }
    public void setJobKey(Long jobKey) { this.jobKey = jobKey; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public OffsetDateTime getThrownAt() { return thrownAt; }
    public void setThrownAt(OffsetDateTime thrownAt) { this.thrownAt = thrownAt; }
}
