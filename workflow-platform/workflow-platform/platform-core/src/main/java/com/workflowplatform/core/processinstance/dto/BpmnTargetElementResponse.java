package com.workflowplatform.core.processinstance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BpmnTargetElementResponse {
    private String elementId;
    private String elementName;
    private String elementType; // Ví dụ: SERVICE_TASK, EXCLUSIVE_GATEWAY
}