package com.reportplatform.core.sharepermission.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** US-14 S1: audit SHARE_PERMISSION_GRANTED. */
public record SharePermissionGrantedEvent(
        UUID eventId, Instant occurredAt,
        SharePermissionId permissionId,
        TenantId ownerTenantId, TenantId granteeTenantId,
        UUID definitionId, PermissionType permissionType
) implements AuditableEvent {
    public SharePermissionGrantedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(permissionId); Objects.requireNonNull(ownerTenantId);
        Objects.requireNonNull(granteeTenantId); Objects.requireNonNull(definitionId);
        Objects.requireNonNull(permissionType);
    }
    public static SharePermissionGrantedEvent of(SharePermissionId p, TenantId owner, TenantId grantee,
                                                 UUID definitionId, PermissionType type) {
        return new SharePermissionGrantedEvent(UUID.randomUUID(), Instant.now(),
                p, owner, grantee, definitionId, type);
    }
    @Override public String auditAction() { return "SHARE_PERMISSION_GRANTED"; }
    @Override public String targetType() { return "SHARE_PERMISSION"; }
    @Override public UUID targetId() { return permissionId.value(); }
    @Override public String metadataJson() {
        return "{\"ownerTenantId\":\"" + ownerTenantId.value()
                + "\",\"granteeTenantId\":\"" + granteeTenantId.value()
                + "\",\"definitionId\":\"" + definitionId
                + "\",\"permissionType\":\"" + permissionType.name() + "\"}";
    }
}
