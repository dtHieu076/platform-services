package com.workflowplatform.core.processdefinition.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessDefinitionView(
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
    public ProcessDefinitionView {
        tags = tags == null
                ? List.of()
                : List.copyOf(tags);
    }
}