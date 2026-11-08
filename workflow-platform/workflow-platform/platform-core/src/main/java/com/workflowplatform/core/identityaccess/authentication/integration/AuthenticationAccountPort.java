package com.workflowplatform.core.identityaccess.authentication.integration;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AuthenticationAccountPort {

    Optional<AccountInfo> findByEmail(String email);

    Optional<AccountInfo> findById(UUID userId);

    UUID createSsoAccount(String email, String displayName);

    void markLogin(UUID userId, Instant now);

    void markEmailVerified(UUID userId);

    record AccountInfo(
                    UUID id,
            String email,
            String displayName,
            String passwordHash,
            String status,
            boolean mustChangePassword,
            Instant deletedAt,
            Instant emailVerifiedAt,
            UUID defaultOrganizationId) {
    }
}