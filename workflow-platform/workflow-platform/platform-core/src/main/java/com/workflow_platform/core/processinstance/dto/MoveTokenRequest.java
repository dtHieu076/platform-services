package com.workflow_platform.core.processinstance.dto;

import lombok.*;
import jakarta.validation.constraints.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MoveTokenRequest {
    @NotBlank(message = "Source activity ID is required")
    private String fromActivityId;
    @NotBlank(message = "Target activity ID is required")
    private String toActivityId;
    @Builder.Default
    private boolean cancelCurrentToken = true;
    @NotBlank(message = "Reason is required")
    @Size(max = 1000, message = "Reason must not exceed 1000 characters")
    private String reason;
    @AssertTrue(message = "Confirmation is required")
    private boolean confirm;
}