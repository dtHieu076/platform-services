package com.yourplatform.sdk.model.response;

public class FailJobResponse {
    private Long jobKey;
    private String status;
    private Integer retryRemaining;
    private Boolean incidentCreated;
    private String incidentId;

    public FailJobResponse() {}

    public Long getJobKey() { return jobKey; }
    public void setJobKey(Long jobKey) { this.jobKey = jobKey; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getRetryRemaining() { return retryRemaining; }
    public void setRetryRemaining(Integer retryRemaining) { this.retryRemaining = retryRemaining; }
    public Boolean getIncidentCreated() { return incidentCreated; }
    public void setIncidentCreated(Boolean incidentCreated) { this.incidentCreated = incidentCreated; }
    public String getIncidentId() { return incidentId; }
    public void setIncidentId(String incidentId) { this.incidentId = incidentId; }
}
