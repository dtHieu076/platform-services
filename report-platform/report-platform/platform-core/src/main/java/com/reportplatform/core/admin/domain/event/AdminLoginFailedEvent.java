package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.DomainEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record AdminLoginFailedEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId,
        Username username,
        int failedAttempts
) implements DomainEvent {

    public AdminLoginFailedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(username, "username");
    }

    public static AdminLoginFailedEvent of(AdminId id, Username u, int attempts) {
        return new AdminLoginFailedEvent(UUID.randomUUID(), Instant.now(), id, u, attempts);
    }
}
