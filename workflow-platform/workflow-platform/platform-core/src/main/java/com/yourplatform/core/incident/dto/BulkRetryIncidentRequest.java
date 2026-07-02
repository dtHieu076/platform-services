package com.yourplatform.core.incident.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
        private OffsetDateTime createdAfter;
        private OffsetDateTime createdBefore;
        private String incidentType;
    }
}
