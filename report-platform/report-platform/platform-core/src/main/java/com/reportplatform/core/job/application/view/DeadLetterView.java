package com.reportplatform.core.job.application.view;

import java.time.Instant;
import java.util.UUID;

public record DeadLetterView(
        UUID id, UUID jobId, UUID tenantId,
        String lastFailureReason, int totalAttempts,
        boolean resolved, Instant deadLetteredAt
) {}
