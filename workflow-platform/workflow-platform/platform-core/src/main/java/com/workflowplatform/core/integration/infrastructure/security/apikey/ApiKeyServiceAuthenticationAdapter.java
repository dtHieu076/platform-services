package com.workflowplatform.core.integration.infrastructure.security.apikey;

import com.workflowplatform.core.integration.application.port.out.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.result.AuthenticatedService;
import java.util.Objects;
import java.util.Optional;

/**
 * Adapter hiện thực {@link ServiceApiKeyAuthenticationPort} dựa trên {@link
 * ApiKeyRequestAuthenticationResolver} (đã có logic verify prefix, secret, trạng thái Service) kết
 * hợp {@link ServiceRepositoryPort} để bổ sung {@code serviceName} và {@code ownerTeamId}.
 */
public final class ApiKeyServiceAuthenticationAdapter implements ServiceApiKeyAuthenticationPort {

  private final ApiKeyRequestAuthenticationResolver resolver;
  private final ServiceRepositoryPort services;

  public ApiKeyServiceAuthenticationAdapter(
      ApiKeyRequestAuthenticationResolver resolver, ServiceRepositoryPort services) {
    this.resolver = Objects.requireNonNull(resolver, "resolver");
    this.services = Objects.requireNonNull(services, "services");
  }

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
