package com.workflowplatform.core.identityaccess.authentication.domain.model;

import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record SsoLoginState(UUID id, OidcState state, PkceVerifier verifier, PkceChallenge challenge, RedirectUri redirectUri, Instant expiresAt, Instant createdAt) {
    public boolean isExpiredAt(Instant now) { return expiresAt.isBefore(now) || expiresAt.equals(now); }
}
