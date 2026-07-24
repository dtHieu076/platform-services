package com.workflowplatform.core.processinstance.dto;

import lombok.*;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartProcessInstanceRequest {
    private String processKey;
    private Map<String, Object> variables;
    private String businessKey;
    private String callerReference;
}
