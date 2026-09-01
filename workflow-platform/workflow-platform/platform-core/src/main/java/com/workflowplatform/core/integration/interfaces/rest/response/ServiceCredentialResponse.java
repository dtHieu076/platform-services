package com.workflowplatform.core.integration.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record ServiceCredentialResponse(UUID id, UUID serviceId, String label, String apiKeyPrefix, Instant issuedAt, Instant expiresAt, Instant revokedAt, UUID issuedBy) {}
