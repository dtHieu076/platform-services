package com.workflow_platform.core.systemconfig.dto;

import lombok.*;
import jakarta.validation.constraints.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSystemConfigsRequest {
    @NotBlank(message = "Config group is required")
    private String group;
    @NotEmpty(message = "Configs list must not be empty")
    private List<SystemConfigItem> configs;
    @NotBlank(message = "Change reason is required")
    @Size(max = 500, message = "Reason must not exceed 500 characters")
    private String reason;
    @Builder.Default
    private boolean testConnectionBeforeSave = true;
}