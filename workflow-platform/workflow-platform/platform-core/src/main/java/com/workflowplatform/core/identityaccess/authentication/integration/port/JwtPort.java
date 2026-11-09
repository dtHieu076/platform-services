package com.workflowplatform.core.identityaccess.authentication.integration.port;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface JwtPort {

    IssuedToken issueAccess(
            UUID userId,
            String email,
            Set<String> roles,
            Set<UUID> teamIds,
            UUID sessionFamilyId,
            UUID organizationId);

    Optional<ParsedToken> parse(String token);

    String hash(String token);

    record IssuedToken(String token, Instant expiresAt) {
    }

    record ParsedToken(
            UUID userId, String email, String jti, Instant expiresAt, UUID organizationId) {
    }
}