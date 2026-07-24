package com.workflowplatform.sdk.dto.job;

import java.time.Instant;
import java.util.Map;

/**
 * One job returned in the {@link FetchJobsResponse#getJobs()} list.
 *
 * <p>
 * Maps 1:1 to the backend's {@code ActivatedJobDto} shape.
 *
 * <p>
 * The SDK's fetch loop converts each of these into a
 * {@link com.workflowplatform.sdk.api.Job} before dispatching to the handler,
 * so this class is normally not exposed to end-user code.
 */
public class ActivatedJob {

    private Long jobKey;
    private String topicName;
    private String processInstanceId;
    private String processKey;
    private String elementId;
    private String elementName;
    private Long elementInstanceKey;
    private Map<String, Object> variables;
    private Instant deadline;
    private Integer retryCount;

    public ActivatedJob() {
    }

    public Long getJobKey() {
        return jobKey;
    }

    public void setJobKey(Long jobKey) {
        this.jobKey = jobKey;
    }

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }

    public String getProcessInstanceId() {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId) {
        this.processInstanceId = processInstanceId;
    }

    public String getProcessKey() {
        return processKey;
    }

    public void setProcessKey(String processKey) {
        this.processKey = processKey;
    }

    public String getElementId() {
        return elementId;
    }

    public void setElementId(String elementId) {
        this.elementId = elementId;
    }

    public String getElementName() {
        return elementName;
    }

    public void setElementName(String elementName) {
        this.elementName = elementName;
    }

    public Long getElementInstanceKey() {
        return elementInstanceKey;
    }

    public void setElementInstanceKey(Long elementInstanceKey) {
        this.elementInstanceKey = elementInstanceKey;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }

    public Instant getDeadline() {
        return deadline;
    }

    public void setDeadline(Instant deadline) {
        this.deadline = deadline;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }
}