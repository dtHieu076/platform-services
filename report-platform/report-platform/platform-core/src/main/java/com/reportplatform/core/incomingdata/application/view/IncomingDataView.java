package com.reportplatform.core.incomingdata.application.view;

import com.reportplatform.core.incomingdata.domain.model.IncomingDataStatus;

import java.time.Instant;
import java.util.UUID;

public record IncomingDataView(
        UUID id, UUID tenantId, UUID providerId, String correlationId,
        int payloadSizeBytes,
        IncomingDataStatus status,
        Instant receivedAt, Instant expiresAt,
        UUID claimedByJobId, Instant claimedAt, Instant consumedAt
) {}
