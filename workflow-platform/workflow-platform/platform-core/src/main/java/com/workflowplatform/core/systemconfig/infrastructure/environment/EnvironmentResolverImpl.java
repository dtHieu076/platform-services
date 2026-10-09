package com.workflowplatform.core.systemconfig.infrastructure.environment;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.systemconfig.application.port.out.EnvironmentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class EnvironmentResolverImpl implements EnvironmentResolver {
  private final EnvironmentRepository repository;

  @Override
  public UUID resolve(String environmentName) {
    if (environmentName == null || environmentName.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Environment header is required");
    }
    return repository
        .findByName(environmentName.trim().toLowerCase())
        .map(com.workflowplatform.core.systemconfig.domain.model.Environment::id)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "Unknown environment: " + environmentName));
  }
}
