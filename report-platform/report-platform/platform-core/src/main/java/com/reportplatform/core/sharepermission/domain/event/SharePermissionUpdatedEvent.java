package com.reportplatform.core.sharepermission.domain.event;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record SharePermissionUpdatedEvent(
        UUID eventId, Instant occurredAt,
        SharePermissionId permissionId,
        TenantId ownerTenantId, TenantId granteeTenantId,
        UUID definitionId, PermissionType newPermissionType
) implements DomainEvent {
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
}
