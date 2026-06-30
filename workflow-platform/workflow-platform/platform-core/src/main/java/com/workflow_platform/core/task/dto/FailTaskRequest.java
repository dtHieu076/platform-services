package com.workflow_platform.core.task.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FailTaskRequest {
    @NotBlank(message = "Worker ID is required")
    private String workerId;
    @NotBlank(message = "Error message is required")
    @Size(max = 500, message = "Error message must not exceed 500 characters")
    private String errorMessage;
    private String errorDetails;
    private Long retryTimeoutMs;
}