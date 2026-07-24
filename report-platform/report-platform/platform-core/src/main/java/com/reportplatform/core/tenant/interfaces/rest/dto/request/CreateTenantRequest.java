package com.reportplatform.core.tenant.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * REST DTO in. Chỉ validation cấu trúc (@Valid).
 * Validation nghiệp vụ (unique code, ...) ở use case/domain.
 */
public record CreateTenantRequest(
        @NotBlank
        @Pattern(regexp = "^[a-z][a-z0-9-]{2,31}$", message = "tenantCode must match [a-z][a-z0-9-]{2,31}")
        String tenantCode,

        @NotBlank @Size(max = 255)
        String name,

        @Size(max = 1000)
        String description,

        @Positive
        int requestRateLimitPerMin,

        @Positive
        int maxConcurrentJobs,

        @Positive
        int maxJobsPerDay,

        @Size(max = 255)
        String s3Bucket
) {}
