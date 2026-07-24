package com.reportplatform.core.tenant.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TenantResponse(
        UUID id,
        String tenantCode,
        String name,
        String description,
        TenantStatus status,
        Integer requestRateLimitPerMin,
        Integer maxConcurrentJobs,
        Integer maxJobsPerDay,
        String s3Bucket,
        Instant createdAt,
        Instant updatedAt
) {}
