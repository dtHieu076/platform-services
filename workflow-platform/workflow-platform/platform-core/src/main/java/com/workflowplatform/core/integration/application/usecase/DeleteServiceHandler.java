package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.DeleteServiceCommand;
import com.workflowplatform.core.integration.application.port.in.DeleteServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.domain.policy.ServiceLifecyclePolicy;
import java.time.Clock;

public final class DeleteServiceHandler implements DeleteServiceUseCase {
    private final ServiceRepositoryPort services;
    private final EnvironmentResolverPort environments;
    private final ServiceLifecyclePolicy policy;
    private final Clock clock;

    public DeleteServiceHandler(ServiceRepositoryPort services, EnvironmentResolverPort environments, ServiceLifecyclePolicy policy, Clock clock) {
        this.services = services;
        this.environments = environments;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    public Void execute(DeleteServiceCommand command) {
        var environmentId = environments.resolve(command.environment());
        var service = services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
        policy.validateCanDelete(service.status());
        services.save(service.delete(clock.instant()));
        return null;
    }
}
