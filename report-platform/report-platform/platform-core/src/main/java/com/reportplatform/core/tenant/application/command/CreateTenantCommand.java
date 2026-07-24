package com.reportplatform.core.tenant.application.command;

/**
 * Input write use case tạo Tenant. Immutable record.
 * Validation cấu trúc đã làm ở REST @Valid; ở đây coi như đã hợp lệ về format.
 * s3Bucket nullable (optional).
 */
public record CreateTenantCommand(
        String tenantCode,
        String name,
        String description,
        int requestRateLimitPerMin,
        int maxConcurrentJobs,
        int maxJobsPerDay,
        String s3Bucket
) {}
