package com.workflowplatform.core.identityaccess.authentication.integration;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface JwtParserPort {

  Optional<ParsedToken> parse(String token);

  /** SHA-256 hex hash của token — dùng cho blacklist lookup. */
  String hash(String token);

  record ParsedToken(UUID userId, String email, String jti, Instant expiresAt) {}
}
