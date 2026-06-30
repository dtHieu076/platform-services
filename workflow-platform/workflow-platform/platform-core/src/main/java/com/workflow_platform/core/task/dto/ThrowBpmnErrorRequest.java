package com.workflow_platform.core.task.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThrowBpmnErrorRequest {
    @NotBlank(message = "Worker ID is required")
    private String workerId;
    @NotBlank(message = "Error code is required")
    private String errorCode;
    @NotBlank(message = "Error message is required")
    @Size(max = 500, message = "Error message must not exceed 500 characters")
    private String errorMessage;
    private Map<String, Object> variables;
}