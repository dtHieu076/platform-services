package com.workflowplatform.core.infrastructure.security;

import java.util.Optional;

/**
 * Reads the current authenticated caller from the Spring Security context.
 * Feature services must depend on this instead of touching
 * SecurityContextHolder or HTTP headers directly, so authentication
 * mechanics stay isolated in the infrastructure layer.
 */
public interface AuthContextService {

    /** Returns the current AdminUI user, if the caller authenticated via Bearer JWT. */
    Optional<CurrentUser> getCurrentUser();

    /** Returns the current satellite service principal, if the caller authenticated via X-Api-Key. */
    Optional<CurrentServicePrincipal> getCurrentServicePrincipal();

    /** Returns the current user, throwing BusinessException(UNAUTHENTICATED) if absent. */
    CurrentUser requireCurrentUser();

    /** Returns the current service principal, throwing BusinessException(UNAUTHENTICATED) if absent. */
    CurrentServicePrincipal requireCurrentServicePrincipal();
}
