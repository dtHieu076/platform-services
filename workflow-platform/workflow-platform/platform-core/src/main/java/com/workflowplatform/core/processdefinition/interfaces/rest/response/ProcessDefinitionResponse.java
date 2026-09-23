package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * REST response contract của một quy trình trong danh sách.
 */
public record ProcessDefinitionResponse(
        UUID id,
        String bpmnProcessId,
        String name,
        String description,
        String status,
        int latestVersion,
        UUID ownerTeamId,
        String ownerTeamName,
        List<String> tags,
        long runningInstanceCount,
        long openIncidentCount,
        Instant createdAt,
        Instant updatedAt
        ) {

}
