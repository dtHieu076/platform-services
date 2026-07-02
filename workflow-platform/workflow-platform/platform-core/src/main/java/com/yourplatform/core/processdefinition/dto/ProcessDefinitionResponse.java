package com.yourplatform.core.processdefinition.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Response payload representing basic process definition information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessDefinitionResponse {
    private UUID processDefinitionId;
    private String bpmnProcessId;
    private String name;
    private Integer versionNumber;
    private Long zeebeDeploymentKey;
    private Long zeebeProcessDefinitionKey;
    private String status;
    private UUID ownerTeamId;
    private String ownerTeamName;
    private List<String> tags;
    private UUID deployedBy;
    private OffsetDateTime deployedAt;
    private Integer suspendedInstanceCount; // Added to resolve compiling issue
}