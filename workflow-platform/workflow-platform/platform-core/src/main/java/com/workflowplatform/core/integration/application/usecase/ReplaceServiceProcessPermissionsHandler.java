package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.ReplaceServiceProcessPermissionsCommand;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceProcessPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import com.workflowplatform.core.integration.domain.policy.ServicePermissionPolicy;
import java.util.List;

public final class ReplaceServiceProcessPermissionsHandler implements ReplaceServiceProcessPermissionsUseCase {
    private final ServiceRepositoryPort services;
    private final ServiceProcessPermissionRepositoryPort permissions;
    private final EnvironmentResolverPort environments;
    private final ServicePermissionPolicy policy;

    public ReplaceServiceProcessPermissionsHandler(ServiceRepositoryPort services, ServiceProcessPermissionRepositoryPort permissions, EnvironmentResolverPort environments, ServicePermissionPolicy policy) {
        this.services = services;
        this.permissions = permissions;
        this.environments = environments;
        this.policy = policy;
    }

    @Override
    public List<ServiceProcessPermissionView> execute(ReplaceServiceProcessPermissionsCommand command) {
        var environmentId = environments.resolve(command.environment());
        services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
        policy.validateProcessPermissions(command.processDefinitionIds());
        permissions.replace(command.serviceId(), command.processDefinitionIds(), command.actorId());
        return permissions.list(command.serviceId());
    }
}
