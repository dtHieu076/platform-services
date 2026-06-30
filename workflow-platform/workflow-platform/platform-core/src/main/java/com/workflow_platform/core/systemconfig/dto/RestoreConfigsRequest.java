package com.workflow_platform.core.systemconfig.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RestoreConfigsRequest {
    @NotNull(message = "Config map is required")
    private Map<String, Object> config;
    @Builder.Default
    private boolean dryRun = true;
    @NotBlank(message = "Restore reason is required")
    private String reason;
}