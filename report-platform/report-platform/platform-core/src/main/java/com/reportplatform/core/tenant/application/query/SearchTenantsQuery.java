package com.reportplatform.core.tenant.application.query;

import com.reportplatform.core.tenant.domain.model.TenantStatus;

/**
 * Query filter cho READ side. status nullable = tất cả.
 * page 0-based; pageSize BẮT BUỘC > 0.
 */
public record SearchTenantsQuery(
        String keyword,
        TenantStatus status,
        int page,
        int pageSize
) {
    public SearchTenantsQuery {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (pageSize <= 0 || pageSize > 200) {
            throw new IllegalArgumentException("pageSize must be in (0..200], got " + pageSize);
        }
    }
}
