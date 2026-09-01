package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.ActivateServiceCommand;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.ActivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.domain.policy.ServiceLifecyclePolicy;
import java.time.Clock;

public final class ActivateServiceHandler implements ActivateServiceUseCase {
    private final ServiceRepositoryPort services;
    private final EnvironmentResolverPort environments;
    private final ServiceLifecyclePolicy policy;
    private final ServiceViewMapper mapper;
    private final Clock clock;

    public ActivateServiceHandler(ServiceRepositoryPort services, EnvironmentResolverPort environments, ServiceLifecyclePolicy policy, ServiceViewMapper mapper, Clock clock) {
        this.services = services;
        this.environments = environments;
        this.policy = policy;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public ServiceDetailView execute(ActivateServiceCommand command) {
        var environmentId = environments.resolve(command.environment());
        var service = services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
        policy.validateCanActivate(service.status());
        return mapper.toDetail(services.save(service.activate(clock.instant())));
    }
}
