package com.reportplatform.core.reportdefinition.application.port.out;

import java.util.UUID;

/**
 * Port cross-context: hỏi tenant có ACTIVE không (US-010 S8). Adapter gọi
 * tenant.GetTenantUseCase, trả boolean để không rò tenant domain enum.
 */
public interface TenantStatusLookupPort {
    boolean isActive(UUID tenantId);
}
