package com.workflowplatform.core.incident.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkRetryIncidentRequest {
    private Filters filters;
    private String note;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Filters {
        private UUID processDefinitionId;
        private UUID topicId;
        private Instant createdAfter;
        private Instant createdBefore;
        private String incidentType;
    }
}
