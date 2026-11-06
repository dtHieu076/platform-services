package com.workflowplatform.core.selfhealing.dto.request;

public record CreateLlmProviderConfigRequest(
    String name,
    String provider,
    String baseUrl,
    String model,
    String apiKey,
    Integer timeoutMs,
    Double temperature,
    Integer maxTokens,
    Boolean cacheEnabled,
    Boolean enabled) {}
