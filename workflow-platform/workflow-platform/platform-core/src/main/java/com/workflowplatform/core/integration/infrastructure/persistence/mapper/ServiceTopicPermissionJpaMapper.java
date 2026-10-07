package com.workflowplatform.core.integration.infrastructure.persistence.mapper;

import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceTopicPermissionJpaEntity;
import java.time.Instant;
import java.util.UUID;

public final class ServiceTopicPermissionJpaMapper {

    public ServiceTopicPermissionJpaEntity toEntity(
            UUID serviceId,
            UUID topicId,
            String topicName,
            UUID actorId,
            Instant now
    ) {
        var entity = new ServiceTopicPermissionJpaEntity();

        entity.setId(UUID.randomUUID());
        entity.setServiceId(serviceId);
        entity.setTopicId(topicId);
        entity.setTopicName(topicName);
        entity.setGrantedAt(now);
        entity.setGrantedBy(actorId);
        entity.setRevokedAt(null);

        return entity;
    }

    public ServiceTopicPermissionView toView(
            ServiceTopicPermissionJpaEntity entity
    ) {
        return new ServiceTopicPermissionView(
                entity.getId(),
                entity.getServiceId(),
                entity.getTopicId(),
                entity.getTopicName(),
                entity.getGrantedAt(),
                entity.getGrantedBy(),
                entity.getRevokedAt(),
                entity.getRevokedBy()
        );
    }
}