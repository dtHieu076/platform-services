package com.workflowplatform.core.processinstance.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateVariableRequest {
    private String variableName;
    private Object newValue;
    private Long scopeElementInstanceKey;
    private String reason;
    private Boolean confirm;
}
