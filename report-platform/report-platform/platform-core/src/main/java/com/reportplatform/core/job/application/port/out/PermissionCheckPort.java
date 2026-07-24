package com.reportplatform.core.job.application.port.out;

import java.util.UUID;

/**
 * §8.1 — Cross-feature port. Check consumer tenant có quyền EXECUTE definition.
 * Adapter gọi sharepermission.application.port.in.CheckPermissionUseCase.
 * Cũng cho phép nếu tenant chính là owner (adapter tự xử lý logic đó).
 */
public interface PermissionCheckPort {
    boolean canExecute(UUID granteeTenantId, UUID definitionId, UUID ownerTenantId);
}
