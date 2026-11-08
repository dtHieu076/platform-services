package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationEnvironmentPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthenticationEnvironmentAdapter implements AuthenticationEnvironmentPort {

  private final EnvironmentRepository environments;

  @Override
  public Optional<EnvironmentSummary> findDefaultForOrganization(UUID organizationId) {
    if (organizationId == null) return Optional.empty();

    return environments.findAllByOrganizationIdOrderByDefaultThenCreated(organizationId)
        .stream()
        .findFirst()
        .map(e -> new EnvironmentSummary(e.getId(), e.getName()));
  }
}