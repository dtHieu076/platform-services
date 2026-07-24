package com.reportplatform.core.provider.application.query;

import com.reportplatform.core.provider.domain.model.ProviderStatus;

import java.util.UUID;

public record ListProvidersQuery(
        UUID tenantId,       // nullable — nếu null thì search toàn hệ thống (admin only)
        String keyword,
        ProviderStatus status,
        int page,
        int pageSize
) {
    public ListProvidersQuery {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
