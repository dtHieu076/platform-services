package com.workflowplatform.core.systemconfig.infrastructure.persistence.adapter;

import com.workflowplatform.core.systemconfig.application.port.out.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.domain.model.Environment;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.mapper.EnvironmentJpaMapper;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.repository.EnvironmentSpringDataRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class JpaEnvironmentRepositoryAdapter implements EnvironmentRepository {

    private final EnvironmentSpringDataRepository repository;
    private final EnvironmentJpaMapper mapper;

    public JpaEnvironmentRepositoryAdapter(EnvironmentSpringDataRepository repository, EnvironmentJpaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public Optional<Environment> findByName(String name) {
        return repository.findByName(name).map(mapper::toDomain);
    }

    public Optional<Environment> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    public List<Environment> findAll() {
        return repository.findAll().stream().map(mapper::toDomain).toList();
    }

    public Environment save(Environment environment) {
        return mapper.toDomain(repository.save(mapper.toEntity(environment)));
    }
}
