package com.yourplatform.core.processinstance.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInstanceHistoryResponse {
    private UUID instanceId;
    private String processKey;
    private String businessKey;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
    private String status;
    private List<ElementHistoryItem> elementHistory;
    private List<VariableHistoryItem> variableHistory;
    private List<IncidentHistoryItem> incidentHistory;
    private List<AdminActionItem> adminActions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ElementHistoryItem {
        private Long elementInstanceKey;
        private String elementId;
        private String elementName;
        private String elementType;
        private String state;
        private OffsetDateTime enteredAt;
        private OffsetDateTime exitedAt;
        private String assigneeServiceName;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariableHistoryItem {
        private String variableName;
        private Object oldValue;
        private Object newValue;
        private String changeReason;
        private String changedBy;
        private OffsetDateTime changedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IncidentHistoryItem {
        private UUID incidentId;
        private String incidentType;
        private String incidentMessage;
        private String status;
        private Integer retryAttempts;
        private OffsetDateTime resolvedAt;
        private String resolutionNote;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdminActionItem {
        private String action;
        private String description;
        private String performedBy;
        private OffsetDateTime performedAt;
        private String reason;
    }
}
