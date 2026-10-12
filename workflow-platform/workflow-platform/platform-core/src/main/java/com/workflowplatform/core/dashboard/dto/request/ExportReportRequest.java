package com.workflowplatform.core.dashboard.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;

public record ExportReportRequest(
    @NotBlank(message = "Scope is required") String scope,
    Instant from,
    Instant to,
    @NotBlank(message = "Format is required") String format,
    UUID processDefinitionId) {}
