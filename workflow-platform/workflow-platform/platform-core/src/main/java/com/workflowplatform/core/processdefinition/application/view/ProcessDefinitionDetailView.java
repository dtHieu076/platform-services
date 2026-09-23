package com.workflowplatform.core.processdefinition.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProcessDefinitionDetailView(
        UUID id,
        String bpmnProcessId,
        String name,
        String description,
        String status,
        int latestVersion,
        UUID ownerTeamId,
        String ownerTeamName,
        List<String> tags,
        List<ProcessDefinitionVersionView> versions,
        long runningInstanceCount,
        long openIncidentCount,
        Instant createdAt,
        Instant updatedAt
        ) {

    public ProcessDefinitionDetailView {
        tags = tags == null
                ? List.of()
                : List.copyOf(tags);

        versions = versions == null
                ? List.of()
                : List.copyOf(versions);
    }
}
