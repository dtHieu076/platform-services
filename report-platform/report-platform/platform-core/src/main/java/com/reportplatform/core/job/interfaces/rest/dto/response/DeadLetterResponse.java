package com.reportplatform.core.job.interfaces.rest.dto.response;

import java.time.Instant;
import java.util.UUID;

public record DeadLetterResponse(
        UUID id, UUID jobId, UUID tenantId,
        String lastFailureReason, int totalAttempts,
        boolean resolved, Instant deadLetteredAt
) {}
