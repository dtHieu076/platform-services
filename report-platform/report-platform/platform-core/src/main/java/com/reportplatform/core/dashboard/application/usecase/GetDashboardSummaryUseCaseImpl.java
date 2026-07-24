package com.reportplatform.core.dashboard.application.usecase;

import com.reportplatform.core.dashboard.application.port.in.GetDashboardSummaryUseCase;
import com.reportplatform.core.dashboard.application.port.out.JobStatsPort;
import com.reportplatform.core.dashboard.application.port.out.TenantStatsPort;
import com.reportplatform.core.dashboard.application.query.GetDashboardSummaryQuery;
import com.reportplatform.core.dashboard.application.view.DashboardSummaryView;
import com.reportplatform.core.dashboard.application.view.JobStatsView;
import com.reportplatform.core.dashboard.application.view.TenantStatsView;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * §6 R4 — POJO thuần. Read-only, KHÔNG cần transaction decorator.
 *
 * <p>Logic:
 *  - Resolve time range: nếu fromTime/toTime null → mặc định 24h gần nhất.
 *  - Lấy job stats qua JobStatsPort.
 *  - Nếu query toàn hệ thống (tenantId == null) → thêm tenant stats.
 */
public final class GetDashboardSummaryUseCaseImpl implements GetDashboardSummaryUseCase {

    private static final Duration DEFAULT_WINDOW = Duration.ofHours(24);

    private final JobStatsPort jobStatsPort;
    private final TenantStatsPort tenantStatsPort;

    public GetDashboardSummaryUseCaseImpl(JobStatsPort jobStatsPort, TenantStatsPort tenantStatsPort) {
        this.jobStatsPort = Objects.requireNonNull(jobStatsPort);
        this.tenantStatsPort = Objects.requireNonNull(tenantStatsPort);
    }

    @Override
    public DashboardSummaryView execute(GetDashboardSummaryQuery q) {
        Objects.requireNonNull(q, "query");
        Instant now = Instant.now();
        Instant to = q.toTime() != null ? q.toTime() : now;
        Instant from = q.fromTime() != null ? q.fromTime() : to.minus(DEFAULT_WINDOW);

        JobStatsView jobStats = jobStatsPort.countByStatus(q.tenantId(), from, to);

        TenantStatsView tenantStats = null;
        if (q.tenantId() == null) {
            tenantStats = tenantStatsPort.countByStatus();
        }

        return new DashboardSummaryView(q.tenantId(), from, to, jobStats, tenantStats, now);
    }
}
