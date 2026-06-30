package com.workflow_platform.core.incident.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentDetailResponse {
    private UUID id;
    private String camundaIncidentId;
    private UUID processInstanceId;
    private String processKey;
    private String topicName;
    private String activityId;
    private String activityName;
    private String incidentType;
    private String incidentMessage;
    private String status;
    private int retryAttempts;
    private ZonedDateTime lastRetryAt;
    private ZonedDateTime resolvedAt;
    private String resolvedByName;
    private String resolutionNote;
    private List<IncidentCommentResponse> comments;
    private RelatedTaskInfo relatedTask;
    private ZonedDateTime createdAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RelatedTaskInfo {
        private UUID taskId;
        private String status;
        private Integer retryRemaining;
        private String errorMessage;
        private String errorDetails;
    }
}