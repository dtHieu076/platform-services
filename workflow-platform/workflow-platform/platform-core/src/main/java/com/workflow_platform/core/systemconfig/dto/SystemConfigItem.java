package com.workflow_platform.core.systemconfig.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemConfigItem {
    @NotBlank(message = "Config key is required")
    private String key;
    @NotBlank(message = "Config value is required")
    private String value;
}