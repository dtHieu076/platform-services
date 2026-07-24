package com.reportplatform.core.tenant.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

/**
 * VO cho hạn mức của Tenant.
 * Tất cả các giá trị phải dương.
 */
public record TenantQuota(
        int requestRateLimitPerMin,
        int maxConcurrentJobs,
        int maxJobsPerDay
) implements ValueObject {

    public TenantQuota {
        if (requestRateLimitPerMin <= 0) {
            throw new IllegalArgumentException(
                    "requestRateLimitPerMin must be positive, got: " + requestRateLimitPerMin);
        }
        if (maxConcurrentJobs <= 0) {
            throw new IllegalArgumentException(
                    "maxConcurrentJobs must be positive, got: " + maxConcurrentJobs);
        }
        if (maxJobsPerDay <= 0) {
            throw new IllegalArgumentException(
                    "maxJobsPerDay must be positive, got: " + maxJobsPerDay);
        }
    }

    /** Giá trị mặc định (khớp default trong DB migration V23). */
    public static TenantQuota defaults() {
        return new TenantQuota(120, 20, 5000);
    }
}
