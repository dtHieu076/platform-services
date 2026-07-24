package com.reportplatform.core.tenant.application.usecase;

import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.domain.model.Tenant;

/**
 * Helper thuần tĩnh — chuyển Tenant aggregate → TenantDetailView.
 * KHÔNG có timestamps (createdAt/updatedAt) vì aggregate không giữ chúng;
 * write-side use case trả về view không kèm timestamp (tránh 1 round-trip DB).
 * Client cần timestamp → gọi GetTenantUseCase (đọc qua ReadModel).
 */
final class TenantViewFactory {

    private TenantViewFactory() {}

    static TenantDetailView detailOf(Tenant t) {
        return new TenantDetailView(
                t.id().value(),
                t.tenantCode().value(),
                t.name(),
                t.description(),
                t.status(),
                t.quota().requestRateLimitPerMin(),
                t.quota().maxConcurrentJobs(),
                t.quota().maxJobsPerDay(),
                t.s3Bucket().map(b -> b.value()).orElse(null),
                null,   // createdAt — write side không có
                null    // updatedAt
        );
    }
}
