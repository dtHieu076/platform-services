package com.workflowplatform.core.systemconfig.service;

import java.util.UUID;

/**
 * Resolves the "X-Environment" header value (e.g. "dev", "staging", "production") into the
 * corresponding environments.id UUID. Every feature service depends on this instead of querying
 * EnvironmentRepository directly, keeping environment isolation logic centralized.
 */
public interface EnvironmentResolver {

  /**
   * Resolves an environment name to its UUID, throwing BusinessException with
   * ErrorCode.VALIDATION_ERROR if the environment name is unknown.
   */
  UUID resolve(String environmentName);
}
