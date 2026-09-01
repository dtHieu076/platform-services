package com.workflowplatform.core.integration.infrastructure.persistence.mapper;

import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceJpaEntity;

public final class ServiceJpaMapper {

    public Service toDomain(ServiceJpaEntity e) {
        if (e == null) {
            return null;
        }
        return Service.reconstitute(
                e.getId(),
                e.getEnvironmentId(),
                e.getName(),
                e.getDisplayName(),
                e.getDescription(),
                e.getOwnerTeamId(),
                e.getStatus(),
                e.getCommunicationMode(),
                e.getKafkaCommandTopic(),
                e.getKafkaResultTopic(),
                e.getMaxConcurrentTasks(),
                e.getMaxTasksPerSecond(),
                e.getLastHeartbeatAt(),
                e.getConnectionStatus(),
                e.getCreatedBy(),
                e.getDeletedAt(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    public ServiceJpaEntity toEntity(Service d) {
        if (d == null) {
            return null;
        }
        var e = new ServiceJpaEntity();
        e.setId(d.id().value());
        e.setEnvironmentId(d.environmentId());
        e.setName(d.name().value());
        e.setDisplayName(d.displayName().value());
        e.setDescription(d.description() == null ? null : d.description().value());
        e.setOwnerTeamId(d.ownerTeamId());
        e.setStatus(d.status().dbValue());
        e.setCommunicationMode(d.communicationMode().dbValue());
        e.setKafkaCommandTopic(d.kafkaCommandTopic() == null ? null : d.kafkaCommandTopic().value());
        e.setKafkaResultTopic(d.kafkaResultTopic() == null ? null : d.kafkaResultTopic().value());
        e.setMaxConcurrentTasks(d.maxConcurrentTasks() == null ? null : d.maxConcurrentTasks().value());
        e.setMaxTasksPerSecond(d.maxTasksPerSecond() == null ? null : d.maxTasksPerSecond().value());
        e.setLastHeartbeatAt(d.lastHeartbeatAt());
        e.setConnectionStatus(d.connectionStatus().dbValue());
        e.setCreatedBy(d.createdBy());
        e.setDeletedAt(d.deletedAt());
        e.setCreatedAt(d.createdAt());
        e.setUpdatedAt(d.updatedAt());
        return e;
    }
}
