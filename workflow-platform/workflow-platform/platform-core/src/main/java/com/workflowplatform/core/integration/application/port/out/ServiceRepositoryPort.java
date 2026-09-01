package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.domain.model.Service;
import java.util.Optional;
import java.util.UUID;

public interface ServiceRepositoryPort {
    boolean existsByEnvironmentAndName(UUID environmentId, String name);
    Optional<Service> findById(UUID serviceId);
    Optional<Service> findByIdAndEnvironment(UUID serviceId, UUID environmentId);
    Service save(Service service);
}
