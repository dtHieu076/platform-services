package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessDefinitionListItemResponse {
    private UUID id;
    private String bpmnProcessId;
    private String name;
    private String description;
    private String status;
    private Integer latestVersion;
    private UUID ownerTeamId;
    private String ownerTeamName;
    private List<String> tags;
    private Integer runningInstanceCount;
    private Integer openIncidentCount;
    private Instant createdAt;
    private Instant updatedAt;
}
