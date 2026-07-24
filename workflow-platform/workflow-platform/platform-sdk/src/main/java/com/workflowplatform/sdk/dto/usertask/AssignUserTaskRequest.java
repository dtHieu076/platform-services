package com.workflowplatform.sdk.dto.usertask;

public class AssignUserTaskRequest {
    private String assignee;
    private String action;

    public AssignUserTaskRequest() {}

    public AssignUserTaskRequest(String assignee, String action) {
        this.assignee = assignee;
        this.action = action;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public static final class Builder {
        private String assignee;
        private String action;

        public Builder assignee(String val) { this.assignee = val; return this; }
        public Builder action(String val) { this.action = val; return this; }

        public AssignUserTaskRequest build() {
            return new AssignUserTaskRequest(assignee, action);
        }
    }
}