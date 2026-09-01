package com.workflowplatform.core.auditlog.infrastructure.persistence.mapper;

import com.workflowplatform.core.auditlog.domain.model.AuditLog;
import com.workflowplatform.core.auditlog.infrastructure.persistence.entity.AuditLogJpaEntity;

public final class AuditLogJpaMapper {

    public AuditLogJpaEntity toEntity(AuditLog domain) {
        if (domain == null)
            return null;

        AuditLogJpaEntity entity = new AuditLogJpaEntity();
        entity.setId(domain.id());
        entity.setEnvironmentId(domain.environmentId());
        entity.setActorType(domain.actor().actorType());
        entity.setActorUserId(domain.actor().actorUserId());
        entity.setActorServiceId(domain.actor().actorServiceId());
        entity.setAction(domain.action().value());
        entity.setResourceType(domain.resource().resourceType());
        entity.setResourceId(domain.resource().resourceId());
        entity.setResourceName(domain.resource().resourceName());
        entity.setBeforeState(domain.beforeState().jsonValue());
        entity.setAfterState(domain.afterState().jsonValue());
        entity.setReason(domain.reason());
        entity.setIpAddress(domain.ipAddress());
        entity.setUserAgent(domain.userAgent());
        entity.setRequestId(domain.requestId());
        entity.setCreatedAt(domain.createdAt());
        return entity;
    }

    public AuditLog toDomain(AuditLogJpaEntity entity) {
        if (entity == null)
            return null;

        return AuditLog.reconstitute(
                entity.getId(),
                entity.getEnvironmentId(),
                entity.getActorType(),
                entity.getActorUserId(),
                entity.getActorServiceId(),
                entity.getAction(),
                entity.getResourceType(),
                entity.getResourceId(),
                entity.getResourceName(),
                entity.getBeforeState(),
                entity.getAfterState(),
                entity.getReason(),
                entity.getIpAddress(),
                entity.getUserAgent(),
                entity.getRequestId(),
                entity.getCreatedAt());
    }
}