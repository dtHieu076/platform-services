package com.workflowplatform.core.infrastructure.bpmn;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BpmnTargetElement {
    private String elementId;
    private String elementName;
    private String elementType;
}