package com.workflowplatform.core.systemconfig.infrastructure.persistence.adapter;

import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigRepositoryPort;
import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.mapper.SystemConfigJpaMapper;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.repository.SystemConfigSpringDataRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class JpaSystemConfigRepositoryAdapter implements SystemConfigRepositoryPort {
    private final SystemConfigSpringDataRepository repository;
    private final SystemConfigJpaMapper mapper;

    public JpaSystemConfigRepositoryAdapter(SystemConfigSpringDataRepository repository, SystemConfigJpaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public Optional<SystemConfiguration> find(UUID environmentId, ConfigGroup group, ConfigKey key) {
        return repository.findByEnvironmentIdAndConfigGroupAndConfigKey(environmentId, group.value(), key.value()).map(mapper::toDomain);
    }

    public List<SystemConfiguration> findByEnvironment(UUID environmentId) {
        return repository.findByEnvironmentId(environmentId).stream().map(mapper::toDomain).toList();
    }

    public SystemConfiguration save(SystemConfiguration configuration) {
        return mapper.toDomain(repository.save(mapper.toEntity(configuration)));
    }
}
