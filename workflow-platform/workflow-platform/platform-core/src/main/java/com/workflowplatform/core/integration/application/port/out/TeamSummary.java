package com.workflowplatform.core.integration.application.port.out;

import java.util.UUID;

public record TeamSummary(
    UUID id,
    String displayName) {
}
