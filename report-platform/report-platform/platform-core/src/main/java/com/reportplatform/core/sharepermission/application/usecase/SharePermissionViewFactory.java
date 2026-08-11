package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;

final class SharePermissionViewFactory {
    private SharePermissionViewFactory() {}

    static SharePermissionView of(SharePermission p) {
        return new SharePermissionView(
                p.id().value(),
                p.ownerTenantId().value(),
                p.granteeTenantId().value(),
                p.definitionId(),
                p.permissionType(),
                p.status(),
                p.grantedAt(),
                p.revokedAt(),
                p.expiresAt()
        );
    }
}
