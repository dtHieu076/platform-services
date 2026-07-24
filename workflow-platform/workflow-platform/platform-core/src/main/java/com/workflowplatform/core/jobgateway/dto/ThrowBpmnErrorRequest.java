package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThrowBpmnErrorRequest {
    private String workerId;
    private String errorCode;
    private String errorMessage;
    private Map<String, Object> variables;
}
