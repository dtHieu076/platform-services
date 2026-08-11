package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.AuditActorHint;
import com.reportplatform.core.shared.domain.AuditableEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Phát khi tài khoản bị khóa tạm do sai mật khẩu quá ngưỡng (US-01 S3). */
public record AdminLockedEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId,
        Username username,
        Instant lockedUntil
) implements AuditableEvent {

    public AdminLockedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(lockedUntil, "lockedUntil");
    }

    public static AdminLockedEvent of(AdminId id, Username u, Instant lockedUntil) {
        return new AdminLockedEvent(UUID.randomUUID(), Instant.now(), id, u, lockedUntil);
    }

    @Override public String auditAction() { return "ADMIN_LOCKED"; }
    @Override public String targetType() { return "ADMIN"; }
    @Override public UUID targetId() { return adminId.value(); }
    @Override public AuditActorHint actorHint() {
        return new AuditActorHint("ADMIN", adminId.value(), username.value());
    }
    @Override public String metadataJson() {
        return "{\"lockedUntil\":\"" + lockedUntil + "\"}";
    }
}