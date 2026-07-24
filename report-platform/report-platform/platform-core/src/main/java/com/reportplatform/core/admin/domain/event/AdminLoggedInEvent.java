package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.DomainEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record AdminLoggedInEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId,
        Username username,
        AdminRole role
) implements DomainEvent {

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
}
