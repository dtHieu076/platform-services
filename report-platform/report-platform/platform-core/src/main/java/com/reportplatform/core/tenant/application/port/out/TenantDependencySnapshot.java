package com.reportplatform.core.tenant.application.port.out;

/**
 * Ảnh chụp số phụ thuộc ACTIVE của một loại tài nguyên thuộc tenant.
 * dependencyType: "CONSUMER" | "PROVIDER" | "REPORT_DEFINITION" | "REPORT_JOB" ...
 */
public record TenantDependencySnapshot(String dependencyType, long activeCount) {
    public boolean hasActive() {
        return activeCount > 0;
    }
}