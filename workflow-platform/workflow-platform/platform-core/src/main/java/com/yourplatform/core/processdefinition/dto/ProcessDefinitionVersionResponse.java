package com.yourplatform.core.processdefinition.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime deployedAt;
    private String changeSummary;
    private String bpmnContent;
}
