package com.reportplatform.core.sharepermission.application.port.out;

import java.util.UUID;

/** Cross-context: hỏi tenant có ACTIVE không (adapter gọi tenant.GetTenantUseCase). */
public interface TenantStatusLookupPort {
    boolean isActive(UUID tenantId);
}
