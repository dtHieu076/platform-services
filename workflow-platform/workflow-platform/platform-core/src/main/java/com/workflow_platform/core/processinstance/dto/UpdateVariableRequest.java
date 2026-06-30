package com.workflow_platform.core.processinstance.dto;

import lombok.*;
import jakarta.validation.constraints.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateVariableRequest {
    @NotBlank(message = "Variable name is required")
    private String variableName;
    @NotNull(message = "New value is required")
    private Object newValue;
    @NotBlank(message = "Value type is required")
    private String valueType;
    @NotBlank(message = "Reason is required")
    @Size(max = 1000, message = "Reason must not exceed 1000 characters")
    private String reason;
    @AssertTrue(message = "Confirmation is required")
    private boolean confirm;
}