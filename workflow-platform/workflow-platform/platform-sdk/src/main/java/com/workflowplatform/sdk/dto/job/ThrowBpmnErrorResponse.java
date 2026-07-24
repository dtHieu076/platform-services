package com.workflowplatform.sdk.dto.job;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/sdk/jobs/{jobKey}/bpmn-error}.
 */
public class ThrowBpmnErrorResponse {

    private Long jobKey;
    private String status;
    private String errorCode;
    private Instant thrownAt;

    public ThrowBpmnErrorResponse() {
    }

    public Long getJobKey() {
        return jobKey;
    }

    public void setJobKey(Long jobKey) {
        this.jobKey = jobKey;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public Instant getThrownAt() {
        return thrownAt;
    }

    public void setThrownAt(Instant thrownAt) {
        this.thrownAt = thrownAt;
    }
}