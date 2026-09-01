package com.workflowplatform.core.processdefinition.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * View DTO đại diện cho một bản ghi Process Definition hiển thị trên bảng danh sách.
 */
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
        int runningInstanceCount,
        int openIncidentCount,
        Instant createdAt,
        Instant updatedAt
) {
    public ProcessDefinitionView {
        tags = tags == null ? List.of() : List.copyOf(tags);
    }
}