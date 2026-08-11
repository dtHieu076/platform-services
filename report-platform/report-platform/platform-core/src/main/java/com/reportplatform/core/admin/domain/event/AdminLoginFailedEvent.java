package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.AuditActorHint;
import com.reportplatform.core.shared.domain.AuditableEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record AdminLoginFailedEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId,
        Username username,
        int failedAttempts
) implements AuditableEvent {

    public AdminLoginFailedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(username, "username");
    }

    public static AdminLoginFailedEvent of(AdminId id, Username u, int attempts) {
        return new AdminLoginFailedEvent(UUID.randomUUID(), Instant.now(), id, u, attempts);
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
    public boolean auditSucceeded() {
        return false;
    } 

    @Override
    public AuditActorHint actorHint() {
        return new AuditActorHint("ADMIN", adminId.value(), username.value());
    }

    @Override
    public String metadataJson() {
        return "{\"failedAttempts\":" + failedAttempts + "}";
    }
}