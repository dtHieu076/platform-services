package com.reportplatform.core.dashboard.application.port.out;

import com.reportplatform.core.dashboard.application.view.JobStatsView;

import java.time.Instant;
import java.util.UUID;

/**
 * §8.1 — Cross-feature port. Dashboard tự khai báo; adapter gọi read side của feature job.
 * tenantId nullable = toàn hệ thống.
 */
public interface JobStatsPort {
    JobStatsView countByStatus(UUID tenantId, Instant fromTime, Instant toTime);
}
