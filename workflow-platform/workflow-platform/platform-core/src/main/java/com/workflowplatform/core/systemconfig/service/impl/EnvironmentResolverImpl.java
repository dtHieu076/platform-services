package com.workflowplatform.core.systemconfig.service.impl;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.Locale;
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
        .findByName(environmentName.trim().toLowerCase(Locale.ROOT))
        .map(EnvironmentEntity::getId)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "Unknown environment: " + environmentName));
  }
}
