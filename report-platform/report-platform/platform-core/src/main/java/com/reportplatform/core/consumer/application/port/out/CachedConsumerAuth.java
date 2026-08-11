package com.reportplatform.core.consumer.application.port.out;

import java.util.UUID;

/**
 * Bản chụp kết quả xác thực consumer để cache (KHÔNG chứa raw key).
 * apiKeyHash lưu để hit vẫn verify BCrypt (bảo mật) mà tránh truy vấn DB.
 * Record primitive → Jackson serialize/deserialize an toàn.
 */
public record CachedConsumerAuth(
        UUID consumerId,
        UUID tenantId,
        String consumerCode,
        String apiKeyHash,
        boolean consumerActive,
        boolean tenantActive
) {}
