package com.reportplatform.core.sharepermission.application.query;

import com.reportplatform.core.sharepermission.domain.model.PermissionStatus;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import java.util.UUID;

/**
 * Filter linh hoạt:
 *  - ownerTenantId != null → list quyền mà tenant này cấp cho tenant khác
 *  - granteeTenantId != null → list quyền mà tenant này được cấp
 *  - definitionId != null → list quyền trên 1 definition cụ thể
 */
public record ListSharePermissionsQuery(
        UUID ownerTenantId,
        UUID granteeTenantId,
        UUID definitionId,
        PermissionType permissionType,
        PermissionStatus status,
        int page, int pageSize
) {
    public ListSharePermissionsQuery {
        if (page < 0) throw new IllegalArgumentException("page >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
