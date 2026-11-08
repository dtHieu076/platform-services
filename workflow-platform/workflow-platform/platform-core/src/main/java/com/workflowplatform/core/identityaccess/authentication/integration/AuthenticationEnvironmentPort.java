package com.workflowplatform.core.identityaccess.authentication.integration;

import java.util.Optional;
import java.util.UUID;

public interface AuthenticationEnvironmentPort {

  Optional<EnvironmentSummary> findDefaultForOrganization(UUID organizationId);

  record EnvironmentSummary(UUID id, String name) {}
}