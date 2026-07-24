package com.reportplatform.core.consumer.application.view;

import com.reportplatform.core.consumer.domain.model.ConsumerStatus;

import java.time.Instant;
import java.util.UUID;

public record ConsumerSummaryView(
        UUID id, UUID tenantId, String consumerCode, String name,
        String apiKeyPrefix, ConsumerStatus status, Instant createdAt
) {}
