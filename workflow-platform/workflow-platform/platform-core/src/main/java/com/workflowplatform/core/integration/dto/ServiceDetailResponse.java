package com.workflowplatform.core.integration.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceDetailResponse {
    private UUID id;
    private String name;
    private String status;
    private String connectionStatus;
    private String communicationMode;
    private List<PermittedTopic> permittedTopics;
    private Stats stats;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermittedTopic {
        private UUID topicId;
        private String topicName;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Stats {
        private Integer totalJobsProcessed;
        private Integer successCount;
        private Integer failureCount;
        private BigDecimal successRate;
        private BigDecimal avgProcessingDurationMs;
        private BigDecimal p95ProcessingDurationMs;
        private Integer currentOpenIncidentCount;
    }
}
