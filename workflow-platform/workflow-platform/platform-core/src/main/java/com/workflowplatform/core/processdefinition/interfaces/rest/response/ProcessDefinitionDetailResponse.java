package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessDefinitionDetailResponse(
        UUID id,
        String bpmnProcessId,
        String name,
        String description,
        String status,
        int latestVersion,
        UUID ownerTeamId,
        String ownerTeamName,
        List<String> tags,
        List<ProcessDefinitionVersionResponse> versions,
        long runningInstanceCount,
        long openIncidentCount,
        Instant createdAt,
        Instant updatedAt
        ) {
}