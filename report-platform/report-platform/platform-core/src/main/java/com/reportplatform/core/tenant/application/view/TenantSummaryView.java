package com.reportplatform.core.tenant.application.view;

import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * View mỏng cho danh sách. ReadModel trả về loại này.
 */
public record TenantSummaryView(
        UUID id,
        String tenantCode,
        String name,
        TenantStatus status,
        Instant createdAt
) {}
