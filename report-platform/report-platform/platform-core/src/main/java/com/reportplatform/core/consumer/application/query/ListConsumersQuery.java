package com.reportplatform.core.consumer.application.query;

import com.reportplatform.core.consumer.domain.model.ConsumerStatus;

import java.util.UUID;

public record ListConsumersQuery(
        UUID tenantId, String keyword, ConsumerStatus status, int page, int pageSize
) {
    public ListConsumersQuery {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
