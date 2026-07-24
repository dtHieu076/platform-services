package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessDefinitionDetailResponse {
    private UUID id;
    private String bpmnProcessId;
    private String name;
    private String description;
    private String status;
    private Integer latestVersion;
    private UUID ownerTeamId;
    private String ownerTeamName;
    private List<String> tags;
    private Map<String, Integer> instanceStats; // running/suspended/completed/terminated/incident
    private List<ProcessDefinitionVersionResponse> versions;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant archivedAt;
    private String archivedReason;
}
