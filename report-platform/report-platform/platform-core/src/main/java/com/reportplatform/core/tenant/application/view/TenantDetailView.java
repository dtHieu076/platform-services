package com.reportplatform.core.tenant.application.view;

import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * View đầy đủ cho màn hình chi tiết.
 */
public record TenantDetailView(
        UUID id,
        String tenantCode,
        String name,
        String description,
        TenantStatus status,
        int requestRateLimitPerMin,
        int maxConcurrentJobs,
        int maxJobsPerDay,
        String s3Bucket,
        Instant createdAt,
        Instant updatedAt
) {}
