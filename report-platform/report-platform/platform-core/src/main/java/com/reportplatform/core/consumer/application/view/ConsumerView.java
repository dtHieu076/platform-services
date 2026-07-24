package com.reportplatform.core.consumer.application.view;

import com.reportplatform.core.consumer.domain.model.ConsumerStatus;

import java.time.Instant;
import java.util.UUID;

public record ConsumerView(
        UUID id, UUID tenantId, String consumerCode, String name, String description,
        String apiKeyPrefix, String webhookUrl, boolean webhookSecretSet,
        ConsumerStatus status, Instant createdAt, Instant updatedAt
) {}
