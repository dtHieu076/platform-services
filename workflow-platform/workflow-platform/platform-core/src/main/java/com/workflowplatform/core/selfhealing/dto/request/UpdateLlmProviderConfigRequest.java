package com.workflowplatform.core.selfhealing.dto.request;

/**
 * Tất cả field đều optional (partial update). apiKey = null → giữ key cũ. apiKey = "" → không đổi
 * (coi như null). apiKey = "xxx" → cập nhật key mới.
 */
public record UpdateLlmProviderConfigRequest(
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
