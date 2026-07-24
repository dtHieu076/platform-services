package com.reportplatform.core.dashboard.application.view;

/**
 * Thống kê job theo trạng thái trong khoảng thời gian.
 */
public record JobStatsView(
        long totalJobs,
        long submitted,
        long resolvingData,
        long rendering,
        long completed,
        long failed,
        long cancelled,
        long deadLetter
) {}
