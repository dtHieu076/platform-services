package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.ReplaceServiceTopicPermissionsCommand;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.integration.domain.policy.ServicePermissionPolicy;
import java.util.List;

public final class ReplaceServiceTopicPermissionsHandler implements ReplaceServiceTopicPermissionsUseCase {
    private final ServiceRepositoryPort services;
    private final ServiceTopicPermissionRepositoryPort permissions;
    private final EnvironmentResolverPort environments;
    private final ServicePermissionPolicy policy;

    public ReplaceServiceTopicPermissionsHandler(ServiceRepositoryPort services, ServiceTopicPermissionRepositoryPort permissions, EnvironmentResolverPort environments, ServicePermissionPolicy policy) {
        this.services = services;
        this.permissions = permissions;
        this.environments = environments;
        this.policy = policy;
    }

    @Override
    public List<ServiceTopicPermissionView> execute(ReplaceServiceTopicPermissionsCommand command) {
        var environmentId = environments.resolve(command.environment());
        services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
        policy.validateTopicPermissions(command.topicNames());
        permissions.replace(command.serviceId(), command.topicNames(), command.actorId());
        return permissions.list(command.serviceId());
    }
}
