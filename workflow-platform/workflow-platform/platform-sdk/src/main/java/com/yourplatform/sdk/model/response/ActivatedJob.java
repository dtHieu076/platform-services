package com.yourplatform.sdk.model.response;

import java.time.OffsetDateTime;
import java.util.Map;

public class ActivatedJob {
    private Long jobKey;
    private String topicName;
    private String processInstanceId;
    private String processKey;
    private String elementId;
    private String elementName;
    private Map<String, Object> variables;
    private OffsetDateTime deadline;
    private Integer retryCount;

    public ActivatedJob() {}

    public Long getJobKey() { return jobKey; }
    public void setJobKey(Long jobKey) { this.jobKey = jobKey; }
    public String getTopicName() { return topicName; }
    public void setTopicName(String topicName) { this.topicName = topicName; }
    public String getProcessInstanceId() { return processInstanceId; }
    public void setProcessInstanceId(String processInstanceId) { this.processInstanceId = processInstanceId; }
    public String getProcessKey() { return processKey; }
    public void setProcessKey(String processKey) { this.processKey = processKey; }
    public String getElementId() { return elementId; }
    public void setElementId(String elementId) { this.elementId = elementId; }
    public String getElementName() { return elementName; }
    public void setElementName(String elementName) { this.elementName = elementName; }
    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }
    public OffsetDateTime getDeadline() { return deadline; }
    public void setDeadline(OffsetDateTime deadline) { this.deadline = deadline; }
    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }
}
