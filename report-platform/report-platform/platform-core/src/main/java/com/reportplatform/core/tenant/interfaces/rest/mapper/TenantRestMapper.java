package com.reportplatform.core.tenant.interfaces.rest.mapper;

import com.reportplatform.core.tenant.application.command.CreateTenantCommand;
import com.reportplatform.core.tenant.application.command.UpdateTenantStatusCommand;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.application.view.TenantSummaryView;
import com.reportplatform.core.tenant.interfaces.rest.dto.request.CreateTenantRequest;
import com.reportplatform.core.tenant.interfaces.rest.dto.request.UpdateTenantStatusRequest;
import com.reportplatform.core.tenant.interfaces.rest.dto.response.TenantResponse;
import com.reportplatform.core.tenant.interfaces.rest.dto.response.TenantSummaryResponse;

import java.util.UUID;

/**
 * §6 R15 — PURE STATIC. Chuyển đổi Request → Command và View → Response.
 * KHÔNG @Component, KHÔNG state.
 */
public final class TenantRestMapper {

    private TenantRestMapper() {}

    public static CreateTenantCommand toCommand(CreateTenantRequest r) {
        return new CreateTenantCommand(
                r.tenantCode(),
                r.name(),
                r.description(),
                r.requestRateLimitPerMin(),
                r.maxConcurrentJobs(),
                r.maxJobsPerDay(),
                r.s3Bucket()
        );
    }

    public static UpdateTenantStatusCommand toCommand(UUID tenantId, UpdateTenantStatusRequest r) {
        return new UpdateTenantStatusCommand(tenantId, r.newStatus(), r.reason());
    }

    public static TenantResponse toResponse(TenantDetailView v) {
        return new TenantResponse(
                v.id(),
                v.tenantCode(),
                v.name(),
                v.description(),
                v.status(),
                v.requestRateLimitPerMin(),
                v.maxConcurrentJobs(),
                v.maxJobsPerDay(),
                v.s3Bucket(),
                v.createdAt(),
                v.updatedAt()
        );
    }

    public static TenantSummaryResponse toResponse(TenantSummaryView v) {
        return new TenantSummaryResponse(v.id(), v.tenantCode(), v.name(), v.status(), v.createdAt());
    }
}
