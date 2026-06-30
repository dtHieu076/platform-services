package com.workflow_platform.core.processinstance.dto;

import lombok.*;
import java.time.ZonedDateTime;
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
    private ZonedDateTime startTime;
    private ZonedDateTime endTime;
    private String status;
    private List<ActivityHistoryInfo> activityHistory;
    private List<VariableHistoryInfo> variableHistory;
    private List<IncidentHistoryInfo> incidentHistory;
    private List<AdminActionHistoryInfo> adminActions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityHistoryInfo {
        private String activityId;
        private String activityName;
        private String activityType;
        private ZonedDateTime startTime;
        private ZonedDateTime endTime;
        private Long durationMs;
        private String assigneeService;
        private String completionType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariableHistoryInfo {
        private String variableName;
        private String oldValue;
        private String newValue;
        private String changeReason;
        private String changedBy;
        private ZonedDateTime changedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IncidentHistoryInfo {
        private UUID incidentId;
        private String incidentType;
        private String incidentMessage;
        private String status;
        private int retryAttempts;
        private ZonedDateTime resolvedAt;
        private String resolutionNote;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdminActionHistoryInfo {
        private String action;
        private String description;
        private String performedBy;
        private ZonedDateTime performedAt;
        private String reason;
    }
}