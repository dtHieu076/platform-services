package com.reportplatform.core.tenant.interfaces.rest.dto.response;

import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.time.Instant;
import java.util.UUID;

public record TenantSummaryResponse(
        UUID id,
        String tenantCode,
        String name,
        TenantStatus status,
        Instant createdAt
) {}
