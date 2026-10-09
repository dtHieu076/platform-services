package com.workflowplatform.core.systemconfig.infrastructure.persistence.mapper;

import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.VersionedConfigValue;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.entity.SystemConfigJpaEntity;
import org.springframework.stereotype.Component;

@Component
public final class SystemConfigJpaMapper {
  public SystemConfiguration toDomain(SystemConfigJpaEntity entity) {
    return SystemConfiguration.reconstitute(
        entity.getId(),
        entity.getEnvironmentId(),
        new ConfigGroup(entity.getConfigGroup()),
        new ConfigKey(entity.getConfigKey()),
        VersionedConfigValue.reconstitute(
            entity.getConfigValue(),
            entity.getPreviousValue(),
            entity.getVersion(),
            entity.isSecret()),
        entity.getUpdatedBy(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  public SystemConfigJpaEntity toEntity(SystemConfiguration domain) {
    SystemConfigJpaEntity entity = new SystemConfigJpaEntity();
    entity.setId(domain.id());
    entity.setEnvironmentId(domain.environmentId());
    entity.setConfigGroup(domain.group().value());
    entity.setConfigKey(domain.key().value());
    entity.setConfigValue(domain.versionedValue().current().value());
    entity.setPreviousValue(
        domain.versionedValue().previous() == null
            ? null
            : domain.versionedValue().previous().value());
    entity.setVersion(domain.versionedValue().version().value());
    entity.setSecret(domain.versionedValue().secret());
    entity.setUpdatedBy(domain.updatedBy());
    return entity;
  }
}
