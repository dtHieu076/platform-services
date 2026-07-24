package com.reportplatform.core.sharepermission.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.event.SharePermissionGrantedEvent;
import com.reportplatform.core.sharepermission.domain.event.SharePermissionRevokedEvent;
import com.reportplatform.core.sharepermission.domain.event.SharePermissionUpdatedEvent;
import com.reportplatform.core.sharepermission.domain.exception.SharePermissionAlreadyRevokedException;
import com.reportplatform.core.sharepermission.domain.exception.SelfShareNotAllowedException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate Root — SharePermission.
 *
 * <p>Đại diện cho việc {@code ownerTenantId} chia sẻ 1 report definition (thuộc mình)
 * cho {@code granteeTenantId} với 1 mức quyền.
 *
 * <p>Invariant:
 * <ul>
 *   <li>{@code ownerTenantId} ≠ {@code granteeTenantId} (không self-share).</li>
 *   <li>{@code definitionId} luôn thuộc {@code ownerTenantId} — enforce ở application service
 *       qua ReadModel/Repository của reportdefinition (KHÔNG import cross-domain trực tiếp).</li>
 *   <li>Revoke đã revoke → throw.</li>
 * </ul>
 */
public final class SharePermission extends AggregateRoot {

    private final SharePermissionId id;
    private final TenantId ownerTenantId;
    private final TenantId granteeTenantId;
    private final UUID definitionId;         // snapshot — không dùng ReportDefinitionId (cross-context)
    private PermissionType permissionType;
    private PermissionStatus status;
    private final Instant grantedAt;
    private Instant revokedAt;

    private SharePermission(SharePermissionId id, TenantId owner, TenantId grantee, UUID definitionId,
                            PermissionType type, PermissionStatus status,
                            Instant grantedAt, Instant revokedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.ownerTenantId = Objects.requireNonNull(owner, "ownerTenantId");
        this.granteeTenantId = Objects.requireNonNull(grantee, "granteeTenantId");
        if (owner.value().equals(grantee.value())) {
            throw new SelfShareNotAllowedException(owner);
        }
        this.definitionId = Objects.requireNonNull(definitionId, "definitionId");
        this.permissionType = Objects.requireNonNull(type, "permissionType");
        this.status = Objects.requireNonNull(status, "status");
        this.grantedAt = Objects.requireNonNull(grantedAt, "grantedAt");
        this.revokedAt = revokedAt;
    }

    /** Grant quyền mới. Trạng thái khởi tạo ACTIVE. */
    public static SharePermission grant(TenantId owner, TenantId grantee,
                                        UUID definitionId, PermissionType type) {
        SharePermission p = new SharePermission(
                SharePermissionId.newId(), owner, grantee, definitionId, type,
                PermissionStatus.ACTIVE, Instant.now(), null);
        p.registerEvent(SharePermissionGrantedEvent.of(p.id, owner, grantee, definitionId, type));
        return p;
    }

    public static SharePermission reconstitute(SharePermissionId id, TenantId owner, TenantId grantee,
                                               UUID definitionId, PermissionType type,
                                               PermissionStatus status, Instant grantedAt,
                                               Instant revokedAt) {
        return new SharePermission(id, owner, grantee, definitionId, type, status, grantedAt, revokedAt);
    }

    // ---- Behavior ----------------------------------------------------------

    public void changePermissionType(PermissionType newType) {
        Objects.requireNonNull(newType, "newType");
        if (this.status != PermissionStatus.ACTIVE) {
            throw new SharePermissionAlreadyRevokedException(this.id);
        }
        if (this.permissionType == newType) return;
        this.permissionType = newType;
        registerEvent(SharePermissionUpdatedEvent.of(
                this.id, this.ownerTenantId, this.granteeTenantId, this.definitionId, newType));
    }

    public void revoke() {
        if (this.status == PermissionStatus.REVOKED) {
            throw new SharePermissionAlreadyRevokedException(this.id);
        }
        this.status = PermissionStatus.REVOKED;
        this.revokedAt = Instant.now();
        registerEvent(SharePermissionRevokedEvent.of(
                this.id, this.ownerTenantId, this.granteeTenantId, this.definitionId));
    }

    // ---- Getters -----------------------------------------------------------

    public SharePermissionId id() { return id; }
    public TenantId ownerTenantId() { return ownerTenantId; }
    public TenantId granteeTenantId() { return granteeTenantId; }
    public UUID definitionId() { return definitionId; }
    public PermissionType permissionType() { return permissionType; }
    public PermissionStatus status() { return status; }
    public Instant grantedAt() { return grantedAt; }
    public Instant revokedAt() { return revokedAt; }
}
