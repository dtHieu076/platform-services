package com.reportplatform.core.sharepermission.infrastructure.tenantlookup;

import com.reportplatform.core.sharepermission.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import com.reportplatform.core.tenant.application.query.GetTenantQuery;

import java.util.Objects;
import java.util.UUID;

/** §8.1 cross-feature adapter. Không import tenant domain enum (dùng var + .name()). */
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
