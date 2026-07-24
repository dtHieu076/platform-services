package com.reportplatform.core.incomingdata.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataStatus;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record IncomingDataResponse(
        UUID id, UUID tenantId, UUID providerId, String correlationId,
        int payloadSizeBytes,
        IncomingDataStatus status,
        Instant receivedAt, Instant expiresAt,
        UUID claimedByJobId, Instant claimedAt, Instant consumedAt
) {}
