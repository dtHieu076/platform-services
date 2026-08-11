package com.reportplatform.core.tenant.application.command;

public record CreateTenantCommand(
        String tenantCode,
        String name,
        String description,
        Integer requestRateLimitPerMin,
        Integer maxConcurrentJobs,
        Integer maxJobsPerDay,
        String s3Bucket
) {}