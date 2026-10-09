package com.workflowplatform.sdk.api.model;

import java.time.Instant;
import java.util.Objects;

/** Snapshot process instance khi start/get. */
public final class ProcessInstance {

  private final String id;
  private final Long zeebeProcessInstanceKey;
  private final String processKey;
  private final Integer processVersion;
  private final String businessKey;
  private final String status;
  private final String startedByType;
  private final Instant startTime;

  private ProcessInstance(Builder builder) {
    this.id = builder.id;
    this.zeebeProcessInstanceKey = builder.zeebeProcessInstanceKey;
    this.processKey = builder.processKey;
    this.processVersion = builder.processVersion;
    this.businessKey = builder.businessKey;
    this.status = builder.status;
    this.startedByType = builder.startedByType;
    this.startTime = builder.startTime;
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getId() {
    return id;
  }

  public Long getZeebeProcessInstanceKey() {
    return zeebeProcessInstanceKey;
  }

  public String getProcessKey() {
    return processKey;
  }

  public Integer getProcessVersion() {
    return processVersion;
  }

  public String getBusinessKey() {
    return businessKey;
  }

  public String getStatus() {
    return status;
  }

  public String getStartedByType() {
    return startedByType;
  }

  public Instant getStartTime() {
    return startTime;
  }

  public boolean isRunning() {
    return "running".equals(status);
  }

  public boolean isEnded() {
    return "completed".equals(status) || "terminated".equals(status);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof ProcessInstance)) {
      return false;
    }
    ProcessInstance p = (ProcessInstance) o;
    return Objects.equals(id, p.id)
        && Objects.equals(zeebeProcessInstanceKey, p.zeebeProcessInstanceKey)
        && Objects.equals(processKey, p.processKey)
        && Objects.equals(processVersion, p.processVersion)
        && Objects.equals(businessKey, p.businessKey)
        && Objects.equals(status, p.status)
        && Objects.equals(startedByType, p.startedByType)
        && Objects.equals(startTime, p.startTime);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        id,
        zeebeProcessInstanceKey,
        processKey,
        processVersion,
        businessKey,
        status,
        startedByType,
        startTime);
  }

  @Override
  public String toString() {
    return "ProcessInstance[id="
        + id
        + ", processKey="
        + processKey
        + ", version="
        + processVersion
        + ", businessKey="
        + businessKey
        + ", status="
        + status
        + ", startTime="
        + startTime
        + "]";
  }

  public static final class Builder {

    private String id;
    private Long zeebeProcessInstanceKey;
    private String processKey;
    private Integer processVersion;
    private String businessKey;
    private String status;
    private String startedByType;
    private Instant startTime;

    private Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder zeebeProcessInstanceKey(Long key) {
      this.zeebeProcessInstanceKey = key;
      return this;
    }

    public Builder processKey(String processKey) {
      this.processKey = processKey;
      return this;
    }

    public Builder processVersion(Integer processVersion) {
      this.processVersion = processVersion;
      return this;
    }

    public Builder businessKey(String businessKey) {
      this.businessKey = businessKey;
      return this;
    }

    public Builder status(String status) {
      this.status = status;
      return this;
    }

    public Builder startedByType(String startedByType) {
      this.startedByType = startedByType;
      return this;
    }

    public Builder startTime(Instant startTime) {
      this.startTime = startTime;
      return this;
    }

    public ProcessInstance build() {
      if (id == null) {
        throw new IllegalStateException("ProcessInstance.id is required");
      }
      return new ProcessInstance(this);
    }
  }
}
