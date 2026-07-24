package com.workflowplatform.sdk.dto.process;

import java.time.Instant;
import java.util.List;

public class ProcessInstanceHistoryResponse {
    private String instanceId;
    private String processKey;
    private String businessKey;
    private Instant startTime;
    private Instant endTime;
    private String status;
    private List<ElementHistoryItem> elementHistory;
    private List<VariableHistoryItem> variableHistory;
    private List<IncidentHistoryItem> incidentHistory;
    private List<AdminActionItem> adminActions;

    public ProcessInstanceHistoryResponse() {}

    public String getInstanceId() { return instanceId; }
    public void setInstanceId(String instanceId) { this.instanceId = instanceId; }

    public String getProcessKey() { return processKey; }
    public void setProcessKey(String processKey) { this.processKey = processKey; }

    public String getBusinessKey() { return businessKey; }
    public void setBusinessKey(String businessKey) { this.businessKey = businessKey; }

    public Instant getStartTime() { return startTime; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }

    public Instant getEndTime() { return endTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<ElementHistoryItem> getElementHistory() { return elementHistory; }
    public void setElementHistory(List<ElementHistoryItem> elementHistory) { this.elementHistory = elementHistory; }

    public List<VariableHistoryItem> getVariableHistory() { return variableHistory; }
    public void setVariableHistory(List<VariableHistoryItem> variableHistory) { this.variableHistory = variableHistory; }

    public List<IncidentHistoryItem> getIncidentHistory() { return incidentHistory; }
    public void setIncidentHistory(List<IncidentHistoryItem> incidentHistory) { this.incidentHistory = incidentHistory; }

    public List<AdminActionItem> getAdminActions() { return adminActions; }
    public void setAdminActions(List<AdminActionItem> adminActions) { this.adminActions = adminActions; }

    // --- Inner Classes ---
    public static class ElementHistoryItem {
        private Long elementInstanceKey;
        private String elementId;
        private String elementName;
        private String elementType;
        private String state;
        private Instant enteredAt;
        private Instant exitedAt;
        private String assigneeServiceName;

        public ElementHistoryItem() {}

        public Long getElementInstanceKey() { return elementInstanceKey; }
        public void setElementInstanceKey(Long elementInstanceKey) { this.elementInstanceKey = elementInstanceKey; }

        public String getElementId() { return elementId; }
        public void setElementId(String elementId) { this.elementId = elementId; }

        public String getElementName() { return elementName; }
        public void setElementName(String elementName) { this.elementName = elementName; }

        public String getElementType() { return elementType; }
        public void setElementType(String elementType) { this.elementType = elementType; }

        public String getState() { return state; }
        public void setState(String state) { this.state = state; }

        public Instant getEnteredAt() { return enteredAt; }
        public void setEnteredAt(Instant enteredAt) { this.enteredAt = enteredAt; }

        public Instant getExitedAt() { return exitedAt; }
        public void setExitedAt(Instant exitedAt) { this.exitedAt = exitedAt; }

        public String getAssigneeServiceName() { return assigneeServiceName; }
        public void setAssigneeServiceName(String assigneeServiceName) { this.assigneeServiceName = assigneeServiceName; }
    }

    public static class VariableHistoryItem {
        private String variableName;
        private Object oldValue;
        private Object newValue;
        private String changeReason;
        private String changedBy;
        private Instant changedAt;

        public VariableHistoryItem() {}

        public String getVariableName() { return variableName; }
        public void setVariableName(String variableName) { this.variableName = variableName; }

        public Object getOldValue() { return oldValue; }
        public void setOldValue(Object oldValue) { this.oldValue = oldValue; }

        public Object getNewValue() { return newValue; }
        public void setNewValue(Object newValue) { this.newValue = newValue; }

        public String getChangeReason() { return changeReason; }
        public void setChangeReason(String changeReason) { this.changeReason = changeReason; }

        public String getChangedBy() { return changedBy; }
        public void setChangedBy(String changedBy) { this.changedBy = changedBy; }

        public Instant getChangedAt() { return changedAt; }
        public void setChangedAt(Instant changedAt) { this.changedAt = changedAt; }
    }

    public static class IncidentHistoryItem {
        private String incidentId;
        private String incidentType;
        private String incidentMessage;
        private String status;
        private Integer retryAttempts;
        private Instant resolvedAt;
        private String resolutionNote;

        public IncidentHistoryItem() {}

        public String getIncidentId() { return incidentId; }
        public void setIncidentId(String incidentId) { this.incidentId = incidentId; }

        public String getIncidentType() { return incidentType; }
        public void setIncidentType(String incidentType) { this.incidentType = incidentType; }

        public String getIncidentMessage() { return incidentMessage; }
        public void setIncidentMessage(String incidentMessage) { this.incidentMessage = incidentMessage; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public Integer getRetryAttempts() { return retryAttempts; }
        public void setRetryAttempts(Integer retryAttempts) { this.retryAttempts = retryAttempts; }

        public Instant getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }

        public String getResolutionNote() { return resolutionNote; }
        public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }
    }

    public static class AdminActionItem {
        private String action;
        private String description;
        private String performedBy;
        private Instant performedAt;
        private String reason;

        public AdminActionItem() {}

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getPerformedBy() { return performedBy; }
        public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

        public Instant getPerformedAt() { return performedAt; }
        public void setPerformedAt(Instant performedAt) { this.performedAt = performedAt; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}