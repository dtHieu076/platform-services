package com.reportplatform.core.dashboard.interfaces.rest.mapper;

import com.reportplatform.core.dashboard.application.view.DashboardSummaryView;
import com.reportplatform.core.dashboard.application.view.JobStatsView;
import com.reportplatform.core.dashboard.application.view.TenantStatsView;
import com.reportplatform.core.dashboard.interfaces.rest.dto.response.DashboardSummaryResponse;
import com.reportplatform.core.dashboard.interfaces.rest.dto.response.JobStatsResponse;
import com.reportplatform.core.dashboard.interfaces.rest.dto.response.TenantStatsResponse;

public final class DashboardRestMapper {
    private DashboardRestMapper() {}

    public static DashboardSummaryResponse toResponse(DashboardSummaryView v) {
        return new DashboardSummaryResponse(
                v.tenantId(), v.fromTime(), v.toTime(),
                toJobStats(v.jobStats()),
                v.tenantStats() == null ? null : toTenantStats(v.tenantStats()),
                v.generatedAt()
        );
    }

    private static JobStatsResponse toJobStats(JobStatsView s) {
        return new JobStatsResponse(
                s.totalJobs(), s.submitted(), s.resolvingData(), s.rendering(),
                s.completed(), s.failed(), s.cancelled(), s.deadLetter());
    }

    private static TenantStatsResponse toTenantStats(TenantStatsView s) {
        return new TenantStatsResponse(
                s.totalTenants(), s.activeTenants(), s.suspendedTenants(), s.archivedTenants());
    }
}
