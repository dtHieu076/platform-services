package com.reportplatform.core.sharepermission.interfaces.rest.mapper;

import com.reportplatform.core.sharepermission.application.command.GrantSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.command.UpdateSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.interfaces.rest.dto.request.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.interfaces.rest.dto.request.UpdateSharePermissionRequest;
import com.reportplatform.core.sharepermission.interfaces.rest.dto.response.SharePermissionResponse;

import java.util.UUID;

public final class SharePermissionRestMapper {
    private SharePermissionRestMapper() {}

    public static GrantSharePermissionCommand toCommand(GrantSharePermissionRequest r) {
        return new GrantSharePermissionCommand(r.ownerTenantId(), r.granteeTenantId(),
                r.definitionId(), r.permissionType(), r.expiresAt());
    }

    public static UpdateSharePermissionCommand toCommand(UUID id, UpdateSharePermissionRequest r) {
        return new UpdateSharePermissionCommand(id, r.newPermissionType());
    }

    public static SharePermissionResponse toResponse(SharePermissionView v) {
        return new SharePermissionResponse(
                v.id(), v.ownerTenantId(), v.granteeTenantId(), v.definitionId(),
                v.permissionType(), v.status(), v.grantedAt(), v.revokedAt(), v.expiresAt()
        );
    }
}
