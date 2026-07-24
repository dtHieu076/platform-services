package com.workflowplatform.core.infrastructure.security;

import java.util.Set;
import java.util.UUID;

/**
 * Minimal JWT issuing/parsing contract used by {@link JwtAuthenticationFilter}
 * and by the login flow (not exposed as a controller in this scaffold, but
 * kept here so the filter and any future AuthController share one implementation).
 */
public interface JwtService {

    /** Parses and validates a bearer token, returning the embedded claims. */
    Claims parse(String token);

    /** Issues a new signed token for the given user. */
    String issue(UUID userId, String email, Set<String> roles, Set<UUID> teamIds);

    record Claims(UUID userId, String email, Set<String> roles, Set<UUID> teamIds) {}
}
