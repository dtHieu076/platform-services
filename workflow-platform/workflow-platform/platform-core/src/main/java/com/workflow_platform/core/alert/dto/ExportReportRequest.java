package com.workflow_platform.core.alert.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportReportRequest {
    @NotBlank(message = "Scope is required")
    private String scope;
    private Map<String, Object> filters;
    @NotBlank(message = "Format is required")
    private String format;
    private UUID processDefinitionId;
}