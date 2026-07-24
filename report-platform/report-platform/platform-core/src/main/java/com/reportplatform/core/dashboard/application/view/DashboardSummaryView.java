package com.reportplatform.core.dashboard.application.view;

import java.time.Instant;
import java.util.UUID;

/**
 * View tổng hợp. tenantStats nullable khi query cho 1 tenant cụ thể.
 */
public record DashboardSummaryView(
        UUID tenantId,          // nullable — null = toàn hệ thống
        Instant fromTime,
        Instant toTime,
        JobStatsView jobStats,
        TenantStatsView tenantStats,   // nullable
        Instant generatedAt
) {}
