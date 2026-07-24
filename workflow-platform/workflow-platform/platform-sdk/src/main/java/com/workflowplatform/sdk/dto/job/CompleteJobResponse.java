package com.workflowplatform.sdk.dto.job;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/sdk/jobs/{jobKey}/complete}.
 */
public class CompleteJobResponse {

    private Long jobKey;
    private String status;
    private Instant completedAt;

    public CompleteJobResponse() {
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

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}