package com.reportplatform.core.sharepermission.application.port.out;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.util.Optional;
import java.util.UUID;

public interface SharePermissionRepository {
    Optional<SharePermission> findById(SharePermissionId id);

    /** Tìm quyền ACTIVE cùng grantee + definition (dùng để check duplicate khi grant). */
    Optional<SharePermission> findActive(TenantId granteeTenantId, UUID definitionId);

    SharePermission save(SharePermission permission);
}
