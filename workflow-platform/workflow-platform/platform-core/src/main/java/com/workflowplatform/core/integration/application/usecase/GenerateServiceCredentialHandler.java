package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.GenerateServiceCredentialCommand;
import com.workflowplatform.core.integration.application.port.in.GenerateServiceCredentialUseCase;
import com.workflowplatform.core.integration.application.port.out.ApiKeyHashPort;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceCredentialRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.view.CredentialCreatedView;
import com.workflowplatform.core.integration.domain.model.ServiceCredential;
import com.workflowplatform.core.integration.domain.policy.ServiceCredentialPolicy;
import java.time.Clock;

public final class GenerateServiceCredentialHandler implements GenerateServiceCredentialUseCase {
    private final ServiceRepositoryPort services;
    private final ServiceCredentialRepositoryPort credentials;
    private final EnvironmentResolverPort environments;
    private final ApiKeyHashPort apiKeys;
    private final ServiceCredentialPolicy policy;
    private final Clock clock;

    public GenerateServiceCredentialHandler(ServiceRepositoryPort services, ServiceCredentialRepositoryPort credentials, EnvironmentResolverPort environments, ApiKeyHashPort apiKeys, ServiceCredentialPolicy policy, Clock clock) {
        this.services = services;
        this.credentials = credentials;
        this.environments = environments;
        this.apiKeys = apiKeys;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    public CredentialCreatedView execute(GenerateServiceCredentialCommand command) {
        var environmentId = environments.resolve(command.environment());
        services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
        policy.validateExpiry(command.expiresAt(), clock.instant());
        if (command.revokeExisting()) {
            credentials.revokeActiveByServiceId(command.serviceId(), command.actorId());
        }
        String rawSecret = apiKeys.generateRawSecret();
        String prefix = apiKeys.prefix(rawSecret);
        ServiceCredential saved = credentials.save(ServiceCredential.issue(command.serviceId(), command.label(), prefix, apiKeys.hash(rawSecret), command.expiresAt(), command.actorId(), clock.instant()));
        return new CredentialCreatedView(saved.id().value(), command.serviceId(), rawSecret, prefix, command.expiresAt());
    }
}
