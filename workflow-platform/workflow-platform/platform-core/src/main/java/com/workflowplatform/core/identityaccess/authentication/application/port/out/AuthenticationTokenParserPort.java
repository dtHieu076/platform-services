package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AuthenticationTokenParserPort {
    Optional<ParsedToken> parse(String token);
    String hash(String token);
    record ParsedToken(UUID userId, String email, String jti, Instant expiresAt) {}
}
