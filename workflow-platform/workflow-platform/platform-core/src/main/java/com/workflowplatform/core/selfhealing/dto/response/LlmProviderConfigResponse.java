package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.UUID;

public record LlmProviderConfigResponse(
    UUID id,
    String name,
    String provider,
    String baseUrl,
    String model,
    String apiKeyPrefix, // KHÔNG trả apiKey thô
    int timeoutMs,
    double temperature,
    Integer maxTokens,
    boolean cacheEnabled,
    boolean enabled,
    boolean active,
    Instant createdAt,
    Instant updatedAt) {}
