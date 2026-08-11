package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.AuditActorHint;
import com.reportplatform.core.shared.domain.AuditableEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record AdminLoggedInEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId,
        Username username,
        AdminRole role
) implements AuditableEvent {

    public AdminLoggedInEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(role, "role");
    }

    public static AdminLoggedInEvent of(AdminId id, Username u, AdminRole r) {
        return new AdminLoggedInEvent(UUID.randomUUID(), Instant.now(), id, u, r);
    }

    @Override
    public String auditAction() {
        return "ADMIN_LOGIN";
    }

    @Override
    public String targetType() {
        return "ADMIN";
    }

    @Override
    public UUID targetId() {
        return adminId.value();
    }

    @Override
    public AuditActorHint actorHint() {
        return new AuditActorHint("ADMIN", adminId.value(), username.value());
    }
}