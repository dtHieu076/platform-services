package com.workflowplatform.core.processinstance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * US-015 extended (bulk terminate). Body of POST /process-instances/bulk-terminate.
 * confirm=true and non-blank reason are mandatory (BR-003, high-risk action).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkTerminateProcessInstanceRequest {

    // Selects which instances to terminate. Null = all instances in caller's scope (capped by service-side safety limit)
    private Filter filter;

    @NotBlank
    private String reason;

    @NotNull
    private Boolean confirm;

    // See US-015 Scenario 2: hint reserved for future JobGateway integration; currently ignored by core logic
    private Boolean notifyActiveWorkers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Filter {
        private List<String> status;
        private UUID processDefinitionId;
        private String processKey;
        private String businessKey;
        private UUID startedByServiceId;
        private Instant startedAfter;
        private Instant startedBefore;
        private Boolean hasIncident;
    }
}