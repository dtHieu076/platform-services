package com.reportplatform.core.sharepermission.domain.event;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record SharePermissionRevokedEvent(
        UUID eventId, Instant occurredAt,
        SharePermissionId permissionId,
        TenantId ownerTenantId, TenantId granteeTenantId, UUID definitionId
) implements DomainEvent {
    public SharePermissionRevokedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(permissionId); Objects.requireNonNull(ownerTenantId);
        Objects.requireNonNull(granteeTenantId); Objects.requireNonNull(definitionId);
    }
    public static SharePermissionRevokedEvent of(SharePermissionId p, TenantId owner,
                                                 TenantId grantee, UUID definitionId) {
        return new SharePermissionRevokedEvent(UUID.randomUUID(), Instant.now(),
                p, owner, grantee, definitionId);
    }
}
