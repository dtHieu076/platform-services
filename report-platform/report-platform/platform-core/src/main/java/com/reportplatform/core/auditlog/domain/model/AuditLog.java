package com.reportplatform.core.auditlog.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate Root — AuditLog.
 * <p>Immutable-ish: chỉ có factory, KHÔNG có setter public.
 * Record dạng append-only — không update sau khi tạo.
 */
public final class AuditLog extends AggregateRoot {

    private final AuditLogId id;
    private final Instant occurredAt;
    private final ActorType actorType;
    private final UUID actorId;             // adminId hoặc tenantId (nullable cho SYSTEM)
    private final String actorLabel;        // username hoặc tenantCode để hiển thị
    private final AuditAction action;
    private final AuditResult result;
    private final String targetType;        // vd "TENANT", "REPORT_JOB"
    private final UUID targetId;            // nullable
    private final String errorCode;         // nullable — chỉ set khi result = FAILURE
    private final String metadataJson;      // nullable — payload chi tiết dạng JSON string

    private AuditLog(AuditLogId id, Instant occurredAt, ActorType actorType, UUID actorId,
                     String actorLabel, AuditAction action, AuditResult result,
                     String targetType, UUID targetId, String errorCode, String metadataJson) {
        this.id = Objects.requireNonNull(id, "id");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
        this.actorType = Objects.requireNonNull(actorType, "actorType");
        this.actorId = actorId;
        this.actorLabel = actorLabel;
        this.action = Objects.requireNonNull(action, "action");
        this.result = Objects.requireNonNull(result, "result");
        this.targetType = targetType;
        this.targetId = targetId;
        this.errorCode = errorCode;
        this.metadataJson = metadataJson;
    }

    public static AuditLog record(ActorType actorType, UUID actorId, String actorLabel,
                                  AuditAction action, AuditResult result,
                                  String targetType, UUID targetId,
                                  String errorCode, String metadataJson) {
        return new AuditLog(AuditLogId.newId(), Instant.now(),
                actorType, actorId, actorLabel, action, result,
                targetType, targetId, errorCode, metadataJson);
    }

    public static AuditLog reconstitute(AuditLogId id, Instant occurredAt, ActorType actorType,
                                        UUID actorId, String actorLabel, AuditAction action,
                                        AuditResult result, String targetType, UUID targetId,
                                        String errorCode, String metadataJson) {
        return new AuditLog(id, occurredAt, actorType, actorId, actorLabel, action, result,
                targetType, targetId, errorCode, metadataJson);
    }

    public AuditLogId id() { return id; }
    public Instant occurredAt() { return occurredAt; }
    public ActorType actorType() { return actorType; }
    public UUID actorId() { return actorId; }
    public String actorLabel() { return actorLabel; }
    public AuditAction action() { return action; }
    public AuditResult result() { return result; }
    public String targetType() { return targetType; }
    public UUID targetId() { return targetId; }
    public String errorCode() { return errorCode; }
    public String metadataJson() { return metadataJson; }
}
