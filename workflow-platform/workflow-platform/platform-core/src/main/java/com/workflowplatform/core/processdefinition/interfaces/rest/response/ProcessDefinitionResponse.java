package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * REST Response DTO đại diện cho một bản ghi quy trình trên giao diện AdminUI.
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
        int runningInstanceCount,
        int openIncidentCount,
        Instant createdAt,
        Instant updatedAt
) {}