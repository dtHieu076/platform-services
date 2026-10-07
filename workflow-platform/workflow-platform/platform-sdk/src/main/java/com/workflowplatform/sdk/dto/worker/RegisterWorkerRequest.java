package com.workflowplatform.sdk.dto.worker;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class RegisterWorkerRequest {

  private String workerId;
  private List<String> topicNames;
  private Integer maxJobs;
  private Long jobTimeoutMs;
  private Map<String, Object> metadata;

  public RegisterWorkerRequest() {}

  public RegisterWorkerRequest(
      String workerId, List<String> topicNames, Integer maxJobs, Long jobTimeoutMs) {
    this(workerId, topicNames, maxJobs, jobTimeoutMs, null);
  }

  public RegisterWorkerRequest(
      String workerId,
      List<String> topicNames,
      Integer maxJobs,
      Long jobTimeoutMs,
      Map<String, Object> metadata) {
    this.workerId = workerId;
    this.topicNames = topicNames;
    this.maxJobs = maxJobs;
    this.jobTimeoutMs = jobTimeoutMs;
    this.metadata = metadata;
  }

  // -------- Builder --------

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Long jobTimeoutMs;
    private Map<String, Object> metadata;

    public Builder workerId(String workerId) {
      this.workerId = workerId;
      return this;
    }

    public Builder topicNames(List<String> topicNames) {
      this.topicNames = topicNames;
      return this;
    }

    public Builder maxJobs(Integer maxJobs) {
      this.maxJobs = maxJobs;
      return this;
    }

    public Builder jobTimeoutMs(Long jobTimeoutMs) {
      this.jobTimeoutMs = jobTimeoutMs;
      return this;
    }

    public Builder metadata(Map<String, Object> metadata) {
      this.metadata = metadata;
      return this;
    }

    public RegisterWorkerRequest build() {
      return new RegisterWorkerRequest(workerId, topicNames, maxJobs, jobTimeoutMs, metadata);
    }
  }

  // -------- Getters / Setters --------

  public String getWorkerId() {
    return workerId;
  }

  public void setWorkerId(String workerId) {
    this.workerId = workerId;
  }

  public List<String> getTopicNames() {
    return topicNames;
  }

  public void setTopicNames(List<String> topicNames) {
    this.topicNames = topicNames;
  }

  public Integer getMaxJobs() {
    return maxJobs;
  }

  public void setMaxJobs(Integer maxJobs) {
    this.maxJobs = maxJobs;
  }

  public Long getJobTimeoutMs() {
    return jobTimeoutMs;
  }

  public void setJobTimeoutMs(Long jobTimeoutMs) {
    this.jobTimeoutMs = jobTimeoutMs;
  }

  public Map<String, Object> getMetadata() {
    return metadata;
  }

  public void setMetadata(Map<String, Object> metadata) {
    this.metadata = metadata;
  }
}
