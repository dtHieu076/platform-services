package com.workflowplatform.core.integration.infrastructure.security.apikey;

import com.workflowplatform.core.integration.application.port.out.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.result.AuthenticatedService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class ApiKeyServiceAuthenticationAdapter implements ServiceApiKeyAuthenticationPort {

  private final ApiKeyRequestAuthenticationResolver resolver;
  private final ServiceRepositoryPort services;

  @Override
  public Optional<AuthenticatedService> authenticate(String rawApiKey) {
    if (rawApiKey == null || rawApiKey.isBlank()) {
      return Optional.empty();
    }
    return resolver
        .resolve(rawApiKey.trim())
        .flatMap(actor -> services.findById(actor.actorId()))
        .map(
            service ->
                new AuthenticatedService(
                    service.id().value(),
                    service.name().value(),
                    service.environmentId(),
                    service.ownerTeamId()));
  }
}
