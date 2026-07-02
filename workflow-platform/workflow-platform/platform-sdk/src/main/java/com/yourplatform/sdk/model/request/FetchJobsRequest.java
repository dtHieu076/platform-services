package com.yourplatform.sdk.model.request;

import java.util.List;

public class FetchJobsRequest {
    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer jobTimeoutMs;
    private Integer longPollMs;

    public FetchJobsRequest() {}

    public FetchJobsRequest(String workerId, List<String> topicNames, Integer maxJobs, Integer jobTimeoutMs, Integer longPollMs) {
        this.workerId = workerId;
        this.topicNames = topicNames;
        this.maxJobs = maxJobs;
        this.jobTimeoutMs = jobTimeoutMs;
        this.longPollMs = longPollMs;
    }

    public String getWorkerId() { return workerId; }
    public void setWorkerId(String workerId) { this.workerId = workerId; }
    public List<String> getTopicNames() { return topicNames; }
    public void setTopicNames(List<String> topicNames) { this.topicNames = topicNames; }
    public Integer getMaxJobs() { return maxJobs; }
    public void setMaxJobs(Integer maxJobs) { this.maxJobs = maxJobs; }
    public Integer getJobTimeoutMs() { return jobTimeoutMs; }
    public void setJobTimeoutMs(Integer jobTimeoutMs) { this.jobTimeoutMs = jobTimeoutMs; }
    public Integer getLongPollMs() { return longPollMs; }
    public void setLongPollMs(Integer longPollMs) { this.longPollMs = longPollMs; }
}
