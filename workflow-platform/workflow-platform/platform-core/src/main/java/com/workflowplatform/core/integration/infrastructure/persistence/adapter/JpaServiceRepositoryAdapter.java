package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceSpringDataRepository;
import java.util.Optional;
import java.util.UUID;

public final class JpaServiceRepositoryAdapter implements ServiceRepositoryPort {
    private final ServiceSpringDataRepository repository;
    private final ServiceJpaMapper mapper;

    public JpaServiceRepositoryAdapter(ServiceSpringDataRepository repository, ServiceJpaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public boolean existsByEnvironmentAndName(UUID environmentId, String name) {
        return repository.existsByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, name);
    }

    @Override
    public Optional<Service> findById(UUID serviceId) {
        return repository.findById(serviceId).map(mapper::toDomain);
    }

    @Override
    public Optional<Service> findByIdAndEnvironment(UUID serviceId, UUID environmentId) {
        return repository.findByIdAndEnvironmentId(serviceId, environmentId).map(mapper::toDomain);
    }

    @Override
    public Service save(Service service) {
        return mapper.toDomain(repository.save(mapper.toEntity(service)));
    }
}
