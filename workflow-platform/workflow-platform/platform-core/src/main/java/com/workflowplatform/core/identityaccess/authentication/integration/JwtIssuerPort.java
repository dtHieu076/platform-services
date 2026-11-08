package com.workflowplatform.core.identityaccess.authentication.integration;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public interface JwtIssuerPort {

    IssuedToken issueAccess(
            UUID userId,
            String email,
            Set<String> roles,
            Set<UUID> teamIds,
            UUID sessionFamilyId,
            UUID organizationId);

    record IssuedToken(String token, Instant expiresAt) {
    }
}