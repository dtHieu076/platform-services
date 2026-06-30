// Path: report-platform/platform-core/src/main/java/com/reportplatform/core/tenant/dto/CreateTenantRequest.java

package com.reportplatform.core.tenant.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTenantRequest {

    @NotBlank(message = "tenantCode is required")
    @Size(max = 64, message = "tenantCode must not exceed 64 characters")
    @Pattern(regexp = "^[a-z0-9-]+$", message = "tenantCode must only contain lowercase letters, numbers, and dashes")
    private String tenantCode;

    @NotBlank(message = "name is required")
    @Size(max = 255, message = "name must not exceed 255 characters")
    private String name;

    @Size(max = 1000, message = "description must not exceed 1000 characters")
    private String description;

    // --- BỔ SUNG VALIDATION HẠN MỨC ---
    @NotNull(message = "requestRateLimitPerMin is required")
    @Positive(message = "requestRateLimitPerMin must be a positive number")
    private Integer requestRateLimitPerMin;

    @Size(max = 255, message = "s3Bucket must not exceed 255 characters")
    private String s3Bucket;

    @NotNull(message = "maxConcurrentJobs is required")
    @Positive(message = "maxConcurrentJobs must be a positive number")
    private Integer maxConcurrentJobs;

    @NotNull(message = "maxJobsPerDay is required")
    @Positive(message = "maxJobsPerDay must be a positive number")
    private Integer maxJobsPerDay;
}