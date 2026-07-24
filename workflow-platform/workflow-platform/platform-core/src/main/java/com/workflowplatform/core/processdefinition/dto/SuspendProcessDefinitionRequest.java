package com.workflowplatform.core.processdefinition.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuspendProcessDefinitionRequest {
    private Boolean suspendRunningInstances;
    private String reason;
}
