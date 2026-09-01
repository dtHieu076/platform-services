package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.ServiceCredentialRepositoryPort;
import com.workflowplatform.core.integration.domain.model.ServiceCredential;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceCredentialJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceCredentialSpringDataRepository;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class JpaServiceCredentialRepositoryAdapter
        implements ServiceCredentialRepositoryPort {

    private final ServiceCredentialSpringDataRepository repository;
    private final ServiceCredentialJpaMapper mapper;
    private final Clock clock;

    public JpaServiceCredentialRepositoryAdapter(
            ServiceCredentialSpringDataRepository repository,
            ServiceCredentialJpaMapper mapper,
            Clock clock
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public ServiceCredential save(
            ServiceCredential credential
    ) {
        return mapper.toDomain(
                repository.save(mapper.toEntity(credential))
        );
    }

    @Override
    public List<ServiceCredential> findByServiceId(
            UUID serviceId
    ) {
        return repository
                .findByServiceIdOrderByIssuedAtDesc(serviceId)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<ServiceCredential> findByApiKeyPrefix(
            String apiKeyPrefix
    ) {
        if (apiKeyPrefix == null || apiKeyPrefix.isBlank()) {
            return Optional.empty();
        }

        return repository
                .findByApiKeyPrefix(apiKeyPrefix.trim())
                .map(mapper::toDomain);
    }

    @Override
    public void revokeActiveByServiceId(
            UUID serviceId,
            UUID revokedBy
    ) {
        repository.revokeActive(
                serviceId,
                clock.instant(),
                revokedBy
        );
    }
}