package com.workflowplatform.core.systemconfig.infrastructure.persistence.mapper;

import com.workflowplatform.core.systemconfig.domain.model.Environment;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.entity.EnvironmentJpaEntity;
import org.springframework.stereotype.Component;

@Component
public final class EnvironmentJpaMapper {
  public Environment toDomain(EnvironmentJpaEntity entity) {
    return Environment.reconstitute(
        entity.getId(),
        entity.getName(),
        entity.getDisplayName(),
        entity.getDescription(),
        entity.isProduction(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  public EnvironmentJpaEntity toEntity(Environment domain) {
    EnvironmentJpaEntity entity = new EnvironmentJpaEntity();
    entity.setId(domain.id());
    entity.setName(domain.name());
    entity.setDisplayName(domain.displayName());
    entity.setDescription(domain.description());
    entity.setProduction(domain.production());
    return entity;
  }
}
