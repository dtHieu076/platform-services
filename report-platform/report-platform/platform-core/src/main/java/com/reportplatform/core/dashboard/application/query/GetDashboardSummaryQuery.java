package com.reportplatform.core.dashboard.application.query;

import java.time.Instant;
import java.util.UUID;

/**
 * Query lấy tổng quan dashboard.
 * tenantId nullable → nếu null: thống kê toàn hệ thống (super admin);
 *                     nếu có: thống kê 1 tenant.
 * fromTime/toTime: khoảng thời gian thống kê job (nullable → mặc định 24h gần nhất do adapter quyết).
 */
public record GetDashboardSummaryQuery(UUID tenantId, Instant fromTime, Instant toTime) {}
