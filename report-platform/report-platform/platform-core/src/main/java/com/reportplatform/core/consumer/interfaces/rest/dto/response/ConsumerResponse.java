package com.reportplatform.core.consumer.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.consumer.domain.model.ConsumerStatus;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ConsumerResponse(
        UUID id, UUID tenantId, String consumerCode, String name, String description,
        String apiKeyPrefix, String webhookUrl, boolean webhookSecretSet,
        ConsumerStatus status, Instant createdAt, Instant updatedAt
) {}
