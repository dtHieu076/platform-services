package com.workflowplatform.sdk.dto.process;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/process-instances} and
 * {@code GET /api/v1/process-instances/{id}} (short form).
 */
public class ProcessInstanceResponse {

    private String instanceId;
    private Long zeebeProcessInstanceKey;
    private String processKey;
    private String processDefinitionId;
    private Integer processVersion;
    private String businessKey;
    private String status;
    private String startedByType;
    private Instant startTime;

    public ProcessInstanceResponse() {
    }

    public String getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(String instanceId) {
        this.instanceId = instanceId;
    }

    public Long getZeebeProcessInstanceKey() {
        return zeebeProcessInstanceKey;
    }

    public void setZeebeProcessInstanceKey(Long zeebeProcessInstanceKey) {
        this.zeebeProcessInstanceKey = zeebeProcessInstanceKey;
    }

    public String getProcessKey() {
        return processKey;
    }

    public void setProcessKey(String processKey) {
        this.processKey = processKey;
    }

    public String getProcessDefinitionId() {
        return processDefinitionId;
    }

    public void setProcessDefinitionId(String processDefinitionId) {
        this.processDefinitionId = processDefinitionId;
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
}