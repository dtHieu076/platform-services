package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessDefinitionVersionResponse {
    private Integer versionNumber;
    private Long zeebeDeploymentKey;
    private Long zeebeProcessDefinitionKey;
    private String deploySource;
    private UUID deployedBy;
    private String deployedByName;
    private Instant deployedAt;
    private String changeSummary;
    private String bpmnContent;
}
