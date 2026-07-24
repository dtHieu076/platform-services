package com.reportplatform.core.auditlog.infrastructure.persistence.mapper;

import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditAction;
import com.reportplatform.core.auditlog.domain.model.AuditLog;
import com.reportplatform.core.auditlog.domain.model.AuditLogId;
import com.reportplatform.core.auditlog.domain.model.AuditResult;
import com.reportplatform.core.auditlog.infrastructure.persistence.entity.AuditLogJpaEntity;

public final class AuditLogJpaMapper {
    private AuditLogJpaMapper() {}

    public static AuditLogJpaEntity toJpa(AuditLog a) {
        AuditLogJpaEntity e = new AuditLogJpaEntity();
        e.setId(a.id().value());
        e.setOccurredAt(a.occurredAt());
        e.setActorType(a.actorType().name());
        e.setActorId(a.actorId());
        e.setActorLabel(a.actorLabel());
        e.setAction(a.action().value());
        e.setResult(a.result().name());
        e.setTargetType(a.targetType());
        e.setTargetId(a.targetId());
        e.setErrorCode(a.errorCode());
        e.setMetadataJson(a.metadataJson());
        return e;
    }

    public static AuditLog toDomain(AuditLogJpaEntity e) {
        return AuditLog.reconstitute(
                AuditLogId.of(e.getId()),
                e.getOccurredAt(),
                ActorType.valueOf(e.getActorType()),
                e.getActorId(),
                e.getActorLabel(),
                AuditAction.of(e.getAction()),
                AuditResult.valueOf(e.getResult()),
                e.getTargetType(),
                e.getTargetId(),
                e.getErrorCode(),
                e.getMetadataJson()
        );
    }
}
