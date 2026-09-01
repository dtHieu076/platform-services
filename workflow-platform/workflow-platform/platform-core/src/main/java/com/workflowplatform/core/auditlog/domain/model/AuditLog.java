package com.workflowplatform.core.auditlog.domain.model;

import com.workflowplatform.core.auditlog.domain.valueobject.AuditAction;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditActor;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditResource;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditSnapshot;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain Aggregate Root đại diện cho một bản ghi kiểm toán bất biến (Immutable Audit Trail - BR-004).
 */
public final class AuditLog {

    private final UUID id;
    private final UUID environmentId;
    private final AuditActor actor;
    private final AuditAction action;
    private final AuditResource resource;
    private final AuditSnapshot beforeState;
    private final AuditSnapshot afterState;
    private final String reason;
    private final String ipAddress;
    private final String userAgent;
    private final String requestId;
    private final Instant createdAt;

    private AuditLog(
            UUID id,
            UUID environmentId,
            AuditActor actor,
            AuditAction action,
            AuditResource resource,
            AuditSnapshot beforeState,
            AuditSnapshot afterState,
            String reason,
            String ipAddress,
            String userAgent,
            String requestId,
            Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.environmentId = environmentId;
        this.actor = Objects.requireNonNull(actor, "actor must not be null");
        this.action = Objects.requireNonNull(action, "action must not be null");
        this.resource = Objects.requireNonNull(resource, "resource must not be null");
        this.beforeState = beforeState == null ? AuditSnapshot.empty() : beforeState;
        this.afterState = afterState == null ? AuditSnapshot.empty() : afterState;
        this.reason = reason;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.requestId = requestId;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public static AuditLog createNew(
            UUID environmentId,
            AuditActor actor,
            AuditAction action,
            AuditResource resource,
            AuditSnapshot beforeState,
            AuditSnapshot afterState,
            String reason,
            String ipAddress,
            String userAgent,
            String requestId,
            Instant now) {
        return new AuditLog(
                UUID.randomUUID(),
                environmentId,
                actor,
                action,
                resource,
                beforeState,
                afterState,
                reason,
                ipAddress,
                userAgent,
                requestId,
                now);
    }

    public static AuditLog reconstitute(
            UUID id,
            UUID environmentId,
            String actorType,
            UUID actorUserId,
            UUID actorServiceId,
            String action,
            String resourceType,
            String resourceId,
            String resourceName,
            String beforeStateJson,
            String afterStateJson,
            String reason,
            String ipAddress,
            String userAgent,
            String requestId,
            Instant createdAt) {
        return new AuditLog(
                id,
                environmentId,
                AuditActor.of(actorType, actorUserId, actorServiceId),
                AuditAction.of(action),
                AuditResource.of(resourceType, resourceId, resourceName),
                AuditSnapshot.of(beforeStateJson),
                AuditSnapshot.of(afterStateJson),
                reason,
                ipAddress,
                userAgent,
                requestId,
                createdAt);
    }

    public UUID id() {
        return id;
    }

    public UUID environmentId() {
        return environmentId;
    }

    public AuditActor actor() {
        return actor;
    }

    public AuditAction action() {
        return action;
    }

    public AuditResource resource() {
        return resource;
    }

    public AuditSnapshot beforeState() {
        return beforeState;
    }

    public AuditSnapshot afterState() {
        return afterState;
    }

    public String reason() {
        return reason;
    }

    public String ipAddress() {
        return ipAddress;
    }

    public String userAgent() {
        return userAgent;
    }

    public String requestId() {
        return requestId;
    }

    public Instant createdAt() {
        return createdAt;
    }
}