package com.yourplatform.sdk.model.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class ProcessInstanceDetailResponse {
    private String id;
    private Long zeebeProcessInstanceKey;
    private String processKey;
    private String status;
    private Instant startTime;
    private Instant endTime;
    private List<Map<String, Object>> activeElements;
    private List<Map<String, Object>> variables;

    public ProcessInstanceDetailResponse() {
    }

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

    public String getProcessKey() {
        return processKey;
    }

    public void setProcessKey(String processKey) {
        this.processKey = processKey;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public List<Map<String, Object>> getActiveElements() {
        return activeElements;
    }

    public void setActiveElements(List<Map<String, Object>> activeElements) {
        this.activeElements = activeElements;
    }

    public List<Map<String, Object>> getVariables() {
        return variables;
    }

    public void setVariables(List<Map<String, Object>> variables) {
        this.variables = variables;
    }
}
