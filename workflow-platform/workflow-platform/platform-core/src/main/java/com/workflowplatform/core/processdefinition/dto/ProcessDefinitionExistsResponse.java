package com.workflowplatform.core.processdefinition.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessDefinitionExistsResponse {
    private String processKey;
    private boolean exists;
}