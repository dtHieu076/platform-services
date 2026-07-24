package com.workflowplatform.sdk.dto.job;

/**
 * Response body for {@code POST /api/v1/sdk/jobs/{jobKey}/fail}.
 *
 * <p>
 * {@link #getIncidentCreated()} = true means the retry budget was
 * exhausted and Zeebe opened an incident. {@link #getIncidentId()} then
 * carries the platform-side incident id for cross-linking.
 */
public class FailJobResponse {

    private Long jobKey;
    private String status;
    private Integer retryRemaining;
    private Boolean incidentCreated;
    private String incidentId;

    public FailJobResponse() {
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

    public Integer getRetryRemaining() {
        return retryRemaining;
    }

    public void setRetryRemaining(Integer retryRemaining) {
        this.retryRemaining = retryRemaining;
    }

    public Boolean getIncidentCreated() {
        return incidentCreated;
    }

    public void setIncidentCreated(Boolean incidentCreated) {
        this.incidentCreated = incidentCreated;
    }

    public String getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(String incidentId) {
        this.incidentId = incidentId;
    }
}
