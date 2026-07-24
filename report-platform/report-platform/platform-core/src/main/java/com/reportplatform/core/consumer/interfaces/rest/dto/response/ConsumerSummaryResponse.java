package com.reportplatform.core.consumer.interfaces.rest.dto.response;

import com.reportplatform.core.consumer.domain.model.ConsumerStatus;

import java.time.Instant;
import java.util.UUID;

public record ConsumerSummaryResponse(
        UUID id, UUID tenantId, String consumerCode, String name,
        String apiKeyPrefix, ConsumerStatus status, Instant createdAt
) {}
