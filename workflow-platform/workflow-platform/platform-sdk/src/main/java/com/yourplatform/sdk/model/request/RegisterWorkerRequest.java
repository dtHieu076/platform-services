package com.yourplatform.sdk.model.request;

import java.util.List;

public class RegisterWorkerRequest {
    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer jobTimeoutMs;

    public RegisterWorkerRequest() {}

    public RegisterWorkerRequest(String workerId, List<String> topicNames, Integer maxJobs, Integer jobTimeoutMs) {
        this.workerId = workerId;
        this.topicNames = topicNames;
        this.maxJobs = maxJobs;
        this.jobTimeoutMs = jobTimeoutMs;
    }

    public String getWorkerId() { return workerId; }
    public void setWorkerId(String workerId) { this.workerId = workerId; }
    public List<String> getTopicNames() { return topicNames; }
    public void setTopicNames(List<String> topicNames) { this.topicNames = topicNames; }
    public Integer getMaxJobs() { return maxJobs; }
    public void setMaxJobs(Integer maxJobs) { this.maxJobs = maxJobs; }
    public Integer getJobTimeoutMs() { return jobTimeoutMs; }
    public void setJobTimeoutMs(Integer jobTimeoutMs) { this.jobTimeoutMs = jobTimeoutMs; }
}
