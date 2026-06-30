package com.workflow_platform.core.processdefinition.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessDefinitionVersionResponse {
    private UUID id;
    private UUID processDefinitionId;
    private int versionNumber;
    private String camundaDeploymentId;
    private String camundaDefinitionId;
    private String bpmnContent;
    private String bpmnHash;
    private String deploySource;
    private String migrationPolicy;
    private UUID deployedBy;
    private String deployedByName;
    private ZonedDateTime deployedAt;
    private String changeSummary;
}