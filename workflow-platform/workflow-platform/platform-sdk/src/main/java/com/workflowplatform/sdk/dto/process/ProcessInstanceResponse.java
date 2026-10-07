package com.workflowplatform.sdk.dto.process;

import java.time.Instant;

public class ProcessInstanceResponse {

  private String id;
  private Long zeebeProcessInstanceKey;
  private String processDefinitionId;
  private String processKey;
  private Integer processVersion;
  private String businessKey;
  private String status;
  private String startedByType;
  private Instant startTime;
  private Instant endTime;

  public ProcessInstanceResponse() {}

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  public Long getZeebeProcessInstanceKey() {
    return zeebeProcessInstanceKey;
  }

  public void setZeebeProcessInstanceKey(Long zeebeProcessInstanceKey) {
    this.zeebeProcessInstanceKey = zeebeProcessInstanceKey;
  }

  public String getProcessDefinitionId() {
    return processDefinitionId;
  }

  public void setProcessDefinitionId(String processDefinitionId) {
    this.processDefinitionId = processDefinitionId;
  }

  public String getProcessKey() {
    return processKey;
  }

  public void setProcessKey(String processKey) {
    this.processKey = processKey;
  }

  public Integer getProcessVersion() {
    return processVersion;
  }

  public void setProcessVersion(Integer processVersion) {
    this.processVersion = processVersion;
  }

  public String getBusinessKey() {
    return businessKey;
  }

  public void setBusinessKey(String businessKey) {
    this.businessKey = businessKey;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getStartedByType() {
    return startedByType;
  }

  public void setStartedByType(String startedByType) {
    this.startedByType = startedByType;
  }

  public Instant getStartTime() {
    return startTime;
  }

  public void setStartTime(Instant startTime) {
    this.startTime = startTime;
  }

  public Instant getEndTime() {
    return endTime;
  }

  public void setEndTime(Instant endTime) {
    this.endTime = endTime;
  }
}
