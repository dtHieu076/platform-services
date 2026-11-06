package com.workflowplatform.core.selfhealing.dto.request;

/**
 * Nếu TẤT CẢ field null → test active config. Nếu có field → test config tạm thời (không lưu DB).
 */
public record TestLlmConnectionRequest(
    String provider,
    String baseUrl,
    String model,
    String apiKey,
    Integer timeoutMs,
    Double temperature) {}
