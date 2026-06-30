package com.workflow_platform.core.processinstance.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TerminateProcessInstanceRequest {
    @NotBlank(message = "Termination reason is required")
    @Size(max = 1000, message = "Reason must not exceed 1000 characters")
    private String reason;
    @Builder.Default
    private boolean notifyActiveWorkers = true;
}