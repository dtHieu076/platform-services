package com.reportplatform.core.dashboard.application.view;

/**
 * Thống kê tenant (chỉ dùng cho dashboard toàn hệ thống).
 */
public record TenantStatsView(
        long totalTenants,
        long activeTenants,
        long suspendedTenants,
        long archivedTenants
) {}
