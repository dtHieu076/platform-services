package com.workflow_platform.core.incident.dto;

import lombok.*;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkRetryIncidentRequest {
    @NotNull(message = "Filters are required")
    private RetryFilters filters;
    private String note;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RetryFilters {
        private UUID processDefinitionId;
        private UUID topicId;
        private ZonedDateTime createdAfter;
        private ZonedDateTime createdBefore;
        private String incidentType;
    }
}