package com.reportplatform.core.job.infrastructure.permission;

import com.reportplatform.core.job.application.port.out.PermissionCheckPort;
import com.reportplatform.core.sharepermission.application.port.in.CheckPermissionUseCase;
import com.reportplatform.core.sharepermission.application.query.CheckPermissionQuery;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import java.util.Objects;
import java.util.UUID;

/**
 * §8.1 — Cross-feature adapter. Impl {@link PermissionCheckPort} bằng cách gọi
 * {@code sharepermission.application.port.in.CheckPermissionUseCase}.
 *
 * <p>Logic: nếu granteeTenant CHÍNH LÀ owner → luôn cho phép (owner tự chạy report của mình).
 * Ngược lại → check share permission EXECUTE.
 */
public final class PermissionCheckAdapter implements PermissionCheckPort {

    private final CheckPermissionUseCase checkPermissionUseCase;

    public PermissionCheckAdapter(CheckPermissionUseCase checkPermissionUseCase) {
        this.checkPermissionUseCase = Objects.requireNonNull(checkPermissionUseCase);
    }

    @Override
    public boolean canExecute(UUID granteeTenantId, UUID definitionId, UUID ownerTenantId) {
        if (granteeTenantId.equals(ownerTenantId)) {
            return true;   // owner luôn được chạy report của chính mình
        }
        return checkPermissionUseCase.execute(
                new CheckPermissionQuery(granteeTenantId, definitionId, PermissionType.EXECUTE));
    }
}
