package com.yourplatform.sdk.model.response;

import java.time.OffsetDateTime;

public class CompleteJobResponse {
    private Long jobKey;
    private String status;
    private OffsetDateTime completedAt;

    public CompleteJobResponse() {}

    public Long getJobKey() { return jobKey; }
    public void setJobKey(Long jobKey) { this.jobKey = jobKey; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public OffsetDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(OffsetDateTime completedAt) { this.completedAt = completedAt; }
}
