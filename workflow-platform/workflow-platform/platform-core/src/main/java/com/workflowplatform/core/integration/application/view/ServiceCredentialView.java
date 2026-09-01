package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.UUID;

public record ServiceCredentialView(
        UUID id,
        UUID serviceId,
        String label,
        String apiKeyPrefix,
        Instant issuedAt,
        Instant expiresAt,
        Instant revokedAt,
        UUID issuedBy) {
}
