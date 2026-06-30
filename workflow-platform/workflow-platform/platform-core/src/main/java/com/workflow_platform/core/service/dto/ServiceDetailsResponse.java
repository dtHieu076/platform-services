package com.workflow_platform.core.service.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceDetailsResponse {
    private UUID id;
    private String name;
    private String displayName;
    private String status;
    private String connectionStatus;
    private String communicationMode;
    private List<PermittedTopicInfo> permittedTopics;
    private ServiceStats stats;
    private ZonedDateTime lastHeartbeatAt;
    private ZonedDateTime createdAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermittedTopicInfo {
        private UUID topicId;
        private String topicName;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ServiceStats {
        private long totalTasksProcessed;
        private long successCount;
        private long failureCount;
        private double successRate;
        private double avgProcessingDurationMs;
        private double p95ProcessingDurationMs;
        private long currentOpenIncidentCount;
    }
}