package com.workflow_platform.core.task.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskResponse {
    private UUID id;
    private String camundaTaskId;
    private String topicName;
    private UUID processInstanceId;
    private String processKey;
    private String businessKey;
    private String activityId;
    private String activityName;
    private String status;
    private String lockedByServiceName;
    private ZonedDateTime lockExpiryTime;
    private int retryCount;
    private Integer retryRemaining;
    private Long processingDurationMs;
    private String errorMessage;
    private ZonedDateTime createdAt;
    private ZonedDateTime completedAt;
}