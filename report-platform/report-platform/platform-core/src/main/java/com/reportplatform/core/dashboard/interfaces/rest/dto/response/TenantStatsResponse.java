package com.reportplatform.core.dashboard.interfaces.rest.dto.response;

public record TenantStatsResponse(
        long totalTenants, long activeTenants, long suspendedTenants, long archivedTenants
) {}
