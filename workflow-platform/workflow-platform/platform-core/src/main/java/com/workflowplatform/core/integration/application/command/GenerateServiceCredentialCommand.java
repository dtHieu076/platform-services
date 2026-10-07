package com.workflowplatform.core.integration.application.command;

import java.util.Objects;
import java.util.UUID;

public record GenerateServiceCredentialCommand(
    String environment,
    UUID serviceId,
    String label,
    Integer expiresInDays,
    boolean revokeExisting,
    UUID actorId) {
  public GenerateServiceCredentialCommand {
    Objects.requireNonNull(environment, "environment must not be null");
    Objects.requireNonNull(serviceId, "serviceId must not be null");
    Objects.requireNonNull(actorId, "actorId must not be null");

    environment = environment.trim();

    if (environment.isBlank()) {
      throw new IllegalArgumentException("environment must not be blank");
    }
  }
}
