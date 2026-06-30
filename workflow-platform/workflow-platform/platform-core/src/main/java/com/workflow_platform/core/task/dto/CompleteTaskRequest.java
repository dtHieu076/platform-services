package com.workflow_platform.core.task.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompleteTaskRequest {
    @NotBlank(message = "Worker ID is required")
    private String workerId;
    private Map<String, Object> variables;
}