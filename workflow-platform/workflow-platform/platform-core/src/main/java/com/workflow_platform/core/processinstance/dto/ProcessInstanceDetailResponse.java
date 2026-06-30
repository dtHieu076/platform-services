package com.workflow_platform.core.processinstance.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInstanceDetailResponse {
    private UUID id;
    private String camundaInstanceId;
    private UUID processDefinitionId;
    private String processKey;
    private String processName;
    private int processVersion;
    private String businessKey;
    private String status;
    private String startedByType;
    private String startedByName;
    private ZonedDateTime startTime;
    private ZonedDateTime endTime;
    private String terminateReason;
    private ActivityInstanceInfo currentActivity;
    private Map<String, Object> variables;
    private List<ActiveTaskInfo> activeTasks;
    private List<OpenIncidentInfo> openIncidents;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityInstanceInfo {
        private String activityId;
        private String activityName;
        private String activityType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActiveTaskInfo {
        private UUID taskId;
        private String camundaTaskId;
        private String topic;
        private String activityId;
        private String activityName;
        private String status;
        private String lockedByService;
        private ZonedDateTime lockExpiryTime;
        private Integer retryRemaining;
        private ZonedDateTime createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OpenIncidentInfo {
        private UUID incidentId;
        private String incidentType;
        private String incidentMessage;
        private ZonedDateTime createdAt;
    }
}