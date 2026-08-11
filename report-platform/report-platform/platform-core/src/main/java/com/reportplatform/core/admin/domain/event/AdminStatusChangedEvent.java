package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminStatus;
import com.reportplatform.core.shared.domain.AuditableEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Phát khi Admin đổi trạng thái (enable/disable) — US-02 S3. Actor ambient. */
public record AdminStatusChangedEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId,
        AdminStatus oldStatus,
        AdminStatus newStatus
) implements AuditableEvent {

    public AdminStatusChangedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(oldStatus, "oldStatus");
        Objects.requireNonNull(newStatus, "newStatus");
    }

    public static AdminStatusChangedEvent of(AdminId id, AdminStatus from, AdminStatus to) {
        return new AdminStatusChangedEvent(UUID.randomUUID(), Instant.now(), id, from, to);
    }

    @Override public String auditAction() { return "ADMIN_STATUS_CHANGED"; }
    @Override public String targetType() { return "ADMIN"; }
    @Override public UUID targetId() { return adminId.value(); }
    @Override public String metadataJson() {
        return "{\"oldStatus\":\"" + oldStatus.name() + "\",\"newStatus\":\"" + newStatus.name() + "\"}";
    }
}
