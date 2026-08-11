package com.reportplatform.core.provider.application.port.out;

import java.util.UUID;

/**
 * Port cross-context: hỏi tenant context xem tenant có đang ACTIVE không.
 * Adapter (provider.infrastructure) gọi tenant.GetTenantUseCase (public in-port).
 */
public interface TenantStatusLookupPort {
    boolean isActive(UUID tenantId);
}
