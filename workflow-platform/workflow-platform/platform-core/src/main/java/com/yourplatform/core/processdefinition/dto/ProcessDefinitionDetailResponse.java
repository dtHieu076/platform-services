package com.yourplatform.core.processdefinition.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime archivedAt;
    private String archivedReason;
}
