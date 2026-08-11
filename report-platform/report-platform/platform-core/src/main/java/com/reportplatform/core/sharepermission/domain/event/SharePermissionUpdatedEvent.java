package com.reportplatform.core.sharepermission.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-15 S2: audit SHARE_PERMISSION_UPDATED. */
public record SharePermissionUpdatedEvent(
        UUID eventId, Instant occurredAt,
        SharePermissionId permissionId,
        TenantId ownerTenantId, TenantId granteeTenantId,
        UUID definitionId, PermissionType newPermissionType
) implements AuditableEvent {
    public SharePermissionUpdatedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(permissionId); Objects.requireNonNull(ownerTenantId);
        Objects.requireNonNull(granteeTenantId); Objects.requireNonNull(definitionId);
        Objects.requireNonNull(newPermissionType);
    }
    public static SharePermissionUpdatedEvent of(SharePermissionId p, TenantId owner,
                                                 TenantId grantee, UUID definitionId,
                                                 PermissionType type) {
        return new SharePermissionUpdatedEvent(UUID.randomUUID(), Instant.now(),
                p, owner, grantee, definitionId, type);
    }
    @Override public String auditAction() { return "SHARE_PERMISSION_UPDATED"; }
    @Override public String targetType() { return "SHARE_PERMISSION"; }
    @Override public UUID targetId() { return permissionId.value(); }
    @Override public String metadataJson() {
        return "{\"newPermissionType\":\"" + newPermissionType.name() + "\"}";
    }
}
