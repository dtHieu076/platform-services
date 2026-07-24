package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompleteJobRequest {
    private String workerId;
    private Map<String, Object> variables;
}
