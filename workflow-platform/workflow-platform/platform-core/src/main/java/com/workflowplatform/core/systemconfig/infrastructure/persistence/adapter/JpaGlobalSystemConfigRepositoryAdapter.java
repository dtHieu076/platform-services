package com.workflowplatform.core.systemconfig.infrastructure.persistence.adapter;

import com.workflowplatform.core.systemconfig.application.port.out.GlobalSystemConfigRepository;
import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigValue;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.mapper.SystemConfigJpaMapper;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.repository.SystemConfigSpringDataRepository;
import java.util.Optional;

public final class JpaGlobalSystemConfigRepositoryAdapter implements GlobalSystemConfigRepository {

    private final SystemConfigSpringDataRepository repository;
    private final SystemConfigJpaMapper mapper;

    public JpaGlobalSystemConfigRepositoryAdapter(
            SystemConfigSpringDataRepository repository,
            SystemConfigJpaMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<SystemConfiguration> find(ConfigGroup group, ConfigKey key) {
        return repository.findByEnvironmentIdAndConfigGroupAndConfigKey(null, group.value(), key.value())
                .map(mapper::toDomain);
    }

    @Override
    public SystemConfiguration save(SystemConfiguration configuration) {
        return mapper.toDomain(repository.save(mapper.toEntity(configuration)));
    }

    @Override
    public Optional<ConfigValue> findValueByKey(ConfigKey key) {
        return repository.findByConfigKey(key.value())
                .map(e -> e.isSecret() ? null : new ConfigValue(e.getConfigValue()));
    }
}