package com.reportplatform.core.sharepermission.domain.event;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record SharePermissionGrantedEvent(
        UUID eventId, Instant occurredAt,
        SharePermissionId permissionId,
        TenantId ownerTenantId, TenantId granteeTenantId,
        UUID definitionId, PermissionType permissionType
) implements DomainEvent {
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
}
