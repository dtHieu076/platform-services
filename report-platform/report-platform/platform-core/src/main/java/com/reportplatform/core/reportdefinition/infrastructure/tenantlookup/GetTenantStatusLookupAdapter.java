package com.reportplatform.core.reportdefinition.infrastructure.tenantlookup;

import com.reportplatform.core.reportdefinition.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import com.reportplatform.core.tenant.application.query.GetTenantQuery;

import java.util.Objects;
import java.util.UUID;

/**
 * §8.1 cross-feature adapter: reportdefinition.infrastructure gọi tenant public in-port.
 * Dùng var + .name() để KHÔNG import tenant.domain.model.TenantStatus. Tenant không tồn tại
 * / lỗi đọc -> coi như không ACTIVE (an toàn: chặn).
 */
public final class GetTenantStatusLookupAdapter implements TenantStatusLookupPort {
    private final GetTenantUseCase getTenantUseCase;

    public GetTenantStatusLookupAdapter(GetTenantUseCase getTenantUseCase) {
        this.getTenantUseCase = Objects.requireNonNull(getTenantUseCase, "getTenantUseCase");
    }

    @Override
    public boolean isActive(UUID tenantId) {
        try {
            var view = getTenantUseCase.execute(new GetTenantQuery(tenantId));
            return "ACTIVE".equals(view.status().name());
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
