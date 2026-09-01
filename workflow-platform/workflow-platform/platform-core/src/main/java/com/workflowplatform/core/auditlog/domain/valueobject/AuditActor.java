package com.workflowplatform.core.auditlog.domain.valueobject;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Value Object đại diện cho chủ thể thực hiện hành động (User, Service hoặc System).
 */
public record AuditActor(
        String actorType,
        UUID actorUserId,
        UUID actorServiceId) {

    public AuditActor {
        Objects.requireNonNull(actorType, "actorType must not be null");
        actorType = actorType.trim().toUpperCase(Locale.ROOT);
        if (!("USER".equals(actorType) || "SERVICE".equals(actorType) || "SYSTEM".equals(actorType))) {
            throw new IllegalArgumentException("INVALID_ACTOR_TYPE: " + actorType);
        }
    }

    public static AuditActor user(UUID userId) {
        return new AuditActor("USER", Objects.requireNonNull(userId, "userId"), null);
    }

    public static AuditActor service(UUID serviceId) {
        return new AuditActor("SERVICE", null, Objects.requireNonNull(serviceId, "serviceId"));
    }

    public static AuditActor system() {
        return new AuditActor("SYSTEM", null, null);
    }

    public static AuditActor of(String actorType, UUID actorUserId, UUID actorServiceId) {
        String type = actorType == null ? "SYSTEM" : actorType.trim().toUpperCase(Locale.ROOT);
        return new AuditActor(type, actorUserId, actorServiceId);
    }
}