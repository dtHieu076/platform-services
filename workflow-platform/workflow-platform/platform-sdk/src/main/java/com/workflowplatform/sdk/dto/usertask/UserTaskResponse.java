package com.workflowplatform.sdk.dto.usertask;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class UserTaskResponse {
    private UUID id;
    private Long zeebeUserTaskKey;
    private UUID processInstanceId;
    private Long elementInstanceKey;
    private String bpmnElementId;
    private String bpmnProcessId;
    private String state;
    private String assignee;
    private List<String> candidateGroups;
    private List<String> candidateUsers;
    private Map<String, Object> variables;
    private String formKey;
    private Integer priority;
    private Instant dueDate;
    private Instant followUpDate;
    private Instant claimedAt;
    private Instant completedAt;
    private Instant createdAt;

    public UserTaskResponse() {}

    // Builder pattern structure matching existing SDK DTO patterns
    public static Builder builder() {
        return new Builder();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Long getZeebeUserTaskKey() { return zeebeUserTaskKey; }
    public void setZeebeUserTaskKey(Long key) { this.zeebeUserTaskKey = key; }

    public UUID getProcessInstanceId() { return processInstanceId; }
    public void setProcessInstanceId(UUID id) { this.processInstanceId = id; }

    public Long getElementInstanceKey() { return elementInstanceKey; }
    public void setElementInstanceKey(Long key) { this.elementInstanceKey = key; }

    public String getBpmnElementId() { return bpmnElementId; }
    public void setBpmnElementId(String id) { this.bpmnElementId = id; }

    public String getBpmnProcessId() { return bpmnProcessId; }
    public void setBpmnProcessId(String id) { this.bpmnProcessId = id; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public List<String> getCandidateGroups() { return candidateGroups; }
    public void setCandidateGroups(List<String> groups) { this.candidateGroups = groups; }

    public List<String> getCandidateUsers() { return candidateUsers; }
    public void setCandidateUsers(List<String> users) { this.candidateUsers = users; }

    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }

    public String getFormKey() { return formKey; }
    public void setFormKey(String key) { this.formKey = key; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public Instant getDueDate() { return dueDate; }
    public void setDueDate(Instant date) { this.dueDate = date; }

    public Instant getFollowUpDate() { return followUpDate; }
    public void setFollowUpDate(Instant date) { this.followUpDate = date; }

    public Instant getClaimedAt() { return claimedAt; }
    public void setClaimedAt(Instant date) { this.claimedAt = date; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant date) { this.completedAt = date; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant date) { this.createdAt = date; }

    public static final class Builder {
        private final UserTaskResponse dto = new UserTaskResponse();

        public Builder id(UUID val) { dto.setId(val); return this; }
        public Builder zeebeUserTaskKey(Long val) { dto.setZeebeUserTaskKey(val); return this; }
        public Builder processInstanceId(UUID val) { dto.setProcessInstanceId(val); return this; }
        public Builder elementInstanceKey(Long val) { dto.setElementInstanceKey(val); return this; }
        public Builder bpmnElementId(String val) { dto.setBpmnElementId(val); return this; }
        public Builder bpmnProcessId(String val) { dto.setBpmnProcessId(val); return this; }
        public Builder state(String val) { dto.setState(val); return this; }
        public Builder assignee(String val) { dto.setAssignee(val); return this; }
        public Builder candidateGroups(List<String> val) { dto.setCandidateGroups(val); return this; }
        public Builder candidateUsers(List<String> val) { dto.setCandidateUsers(val); return this; }
        public Builder variables(Map<String, Object> val) { dto.setVariables(val); return this; }
        public Builder formKey(String val) { dto.setFormKey(val); return this; }
        public Builder priority(Integer val) { dto.setPriority(val); return this; }
        public Builder dueDate(Instant val) { dto.setDueDate(val); return this; }
        public Builder followUpDate(Instant val) { dto.setFollowUpDate(val); return this; }
        public Builder claimedAt(Instant val) { dto.setClaimedAt(val); return this; }
        public Builder completedAt(Instant val) { dto.setCompletedAt(val); return this; }
        public Builder createdAt(Instant val) { dto.setCreatedAt(val); return this; }

        public UserTaskResponse build() { return dto; }
    }
}