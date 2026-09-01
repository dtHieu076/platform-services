package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.ServiceHealthCheckRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceHealthChecksQuery;
import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import com.workflowplatform.core.integration.domain.model.ServiceHealthCheck;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceHealthCheckJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceHealthCheckSpringDataRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;

public final class JpaServiceHealthCheckRepositoryAdapter implements ServiceHealthCheckRepositoryPort {
    private final ServiceHealthCheckSpringDataRepository repository;
    private final ServiceHealthCheckJpaMapper mapper;

    public JpaServiceHealthCheckRepositoryAdapter(ServiceHealthCheckSpringDataRepository repository,
            ServiceHealthCheckJpaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public ServiceHealthCheck save(ServiceHealthCheck healthCheck) {
        repository.save(mapper.toEntity(healthCheck));
        return healthCheck;
    }

    public List<ServiceHealthCheckView> list(ListServiceHealthChecksQuery query) {
        return repository
                .findByServiceIdOrderByCheckedAtDesc(query.serviceId(), PageRequest.of(0, Math.max(1, query.limit())))
                .stream().map(mapper::toView).toList();
    }
}
