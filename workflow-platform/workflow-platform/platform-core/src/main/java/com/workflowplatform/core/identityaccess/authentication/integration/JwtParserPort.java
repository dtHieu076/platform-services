package com.workflowplatform.core.identityaccess.authentication.integration;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface JwtParserPort {

    Optional<ParsedToken> parse(String token);

    String hash(String token);

    record ParsedToken(
            UUID userId, String email, String jti, Instant expiresAt, UUID organizationId) {
    }
}