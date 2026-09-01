package com.workflowplatform.core.systemconfig.application.port.in;

import java.util.UUID;

/**
 * Resolves the "X-Environment" header value (e.g. "dev", "staging",
 * "production") into the corresponding environments.id UUID. Every feature
 * service depends on this instead of querying EnvironmentRepository
 * directly, keeping environment isolation logic (DB spec section 1, BR-030)
 * centralized in a single place.
 */
public interface EnvironmentResolver {

    /**
     * Resolves an environment name to its UUID, throwing BusinessException
     * with ErrorCode.VALIDATION_ERROR if the environment name is unknown.
     */
    UUID resolve(String environmentName);
}
