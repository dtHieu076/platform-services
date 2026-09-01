package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.DeactivateServiceCommand;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.DeactivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import java.time.Clock;

public final class DeactivateServiceHandler implements DeactivateServiceUseCase {
    private final ServiceRepositoryPort services;
    private final EnvironmentResolverPort environments;
    private final ServiceViewMapper mapper;
    private final Clock clock;

    public DeactivateServiceHandler(ServiceRepositoryPort services, EnvironmentResolverPort environments, ServiceViewMapper mapper, Clock clock) {
        this.services = services;
        this.environments = environments;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public ServiceDetailView execute(DeactivateServiceCommand command) {
        var environmentId = environments.resolve(command.environment());
        var service = services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
        return mapper.toDetail(services.save(service.deactivate(clock.instant())));
    }
}
