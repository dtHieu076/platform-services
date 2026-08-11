package com.reportplatform.core.tenant.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateTenantRequest(
        @NotBlank
        @Pattern(regexp = "^[a-z][a-z0-9-]{2,31}$", message = "tenantCode must match [a-z][a-z0-9-]{2,31}")
        String tenantCode,

        @NotBlank @Size(max = 255)
        String name,

        @Size(max = 1000)
        String description,

        @Positive
        Integer requestRateLimitPerMin,
                
        @Positive
        Integer maxConcurrentJobs,
                
        @Positive
        Integer maxJobsPerDay,
                
        @Size(max = 255)
        String s3Bucket
) {
}