package com.workflowplatform.sdk.dto.process;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Full detail response for {@code GET /api/v1/process-instances/{id}}.
 *
 * <p>
 * Includes optional lists of active elements and current variables,
 * populated according to query parameters passed to the endpoint.
 */
public class ProcessInstanceDetailResponse {

    private String id;
    private Long zeebeProcessInstanceKey;
    private String processKey;
    private String processName;
    private Integer processVersion;
    private String businessKey;
    private String status;
    private String startedByType;
    private Instant startTime;
    private Instant endTime;
    private List<Map<String, Object>> activeElements;
    private List<Map<String, Object>> variables;
    private List<Map<String, Object>> activeJobs;
    private List<Map<String, Object>> openIncidents;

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

    public void setZeebeProcessInstanceKey(Long v) {
        this.zeebeProcessInstanceKey = v;
    }

    public String getProcessKey() {
        return processKey;
    }

    public void setProcessKey(String processKey) {
        this.processKey = processKey;
    }

    public String getProcessName() {
        return processName;
    }

    public void setProcessName(String processName) {
        this.processName = processName;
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

    public List<Map<String, Object>> getActiveElements() {
        return activeElements;
    }

    public void setActiveElements(List<Map<String, Object>> v) {
        this.activeElements = v;
    }

    public List<Map<String, Object>> getVariables() {
        return variables;
    }

    public void setVariables(List<Map<String, Object>> variables) {
        this.variables = variables;
    }

    public List<Map<String, Object>> getActiveJobs() {
        return activeJobs;
    }

    public void setActiveJobs(List<Map<String, Object>> activeJobs) {
        this.activeJobs = activeJobs;
    }

    public List<Map<String, Object>> getOpenIncidents() {
        return openIncidents;
    }

    public void setOpenIncidents(List<Map<String, Object>> openIncidents) {
        this.openIncidents = openIncidents;
    }
}