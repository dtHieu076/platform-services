package com.reportplatform.core.consumer.application.port.out;

import java.util.UUID;

/**
 * Port cross-context: hỏi tenant context xem tenant có đang ACTIVE không.
 * Adapter (consumer.infrastructure) gọi tenant.GetTenantUseCase (public in-port).
 * Trả boolean để KHÔNG rò tenant domain enum vào consumer.
 */
public interface TenantStatusLookupPort {
    boolean isActive(UUID tenantId);
}
