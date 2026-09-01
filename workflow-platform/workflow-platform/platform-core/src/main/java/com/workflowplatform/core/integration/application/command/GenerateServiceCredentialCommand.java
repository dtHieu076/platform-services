package com.workflowplatform.core.integration.application.command;

import java.time.Instant;
import java.util.UUID;

public record GenerateServiceCredentialCommand(
        String environment,
        UUID serviceId,
        String label,
        Instant expiresAt,
        boolean revokeExisting,
        UUID actorId) {
}
