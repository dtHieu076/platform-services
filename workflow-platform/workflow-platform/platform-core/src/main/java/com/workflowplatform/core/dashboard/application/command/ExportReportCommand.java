package com.workflowplatform.core.dashboard.application.command;

import java.time.Instant;
import java.util.UUID;

public record ExportReportCommand(
    String environment,
    String scope,
    Instant from,
    Instant to,
    String format,
    UUID processDefinitionId,
    UUID actorId) {
}
