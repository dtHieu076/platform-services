package com.workflowplatform.core.identityaccess.authentication.domain.model;

import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public final class AuthenticationAccount {
    private final AuthenticationAccountId id;
    private final AuthenticationEmail email;
    private final String displayName;
    private final HashedPassword passwordHash;
    private final AuthenticationStatus status;
    private final Instant deletedAt;

    private AuthenticationAccount(AuthenticationAccountId id, AuthenticationEmail email, String displayName, HashedPassword passwordHash, AuthenticationStatus status, Instant deletedAt) {
        this.id = id; this.email = email; this.displayName = displayName; this.passwordHash = passwordHash; this.status = status; this.deletedAt = deletedAt;
    }
    public static AuthenticationAccount reconstitute(UUID id, String email, String displayName, String passwordHash, String status, Instant deletedAt) {
        return new AuthenticationAccount(AuthenticationAccountId.of(id), AuthenticationEmail.of(email), displayName, HashedPassword.of(passwordHash), AuthenticationStatus.fromDbValue(status), deletedAt);
    }
    public boolean isDisabled() { return deletedAt != null || status == AuthenticationStatus.DISABLED; }
    public AuthenticationAccountId id() { return id; } public AuthenticationEmail email() { return email; } public String displayName() { return displayName; } public HashedPassword passwordHash() { return passwordHash; } public AuthenticationStatus status() { return status; } public Instant deletedAt() { return deletedAt; }
}
