package com.workflow_platform.core.processinstance.dto;

import lombok.Value;
import java.util.Map;
import jakarta.validation.constraints.NotBlank;

@Value
public class StartProcessInstanceRequest {
    @NotBlank(message = "Process key is required")
    String processKey;
    String businessKey;
    Map<String, Object> variables;
    String callerReference;
}
