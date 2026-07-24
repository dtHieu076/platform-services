package com.workflowplatform.core.processdefinition.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessDefinitionLookupResponse {
    private UUID processDefinitionId;
    private String processKey; // maps with bpmnProcessId
    private String processName; // maps with name
    private int latestVersion;
    private String ownerTeamName;
}