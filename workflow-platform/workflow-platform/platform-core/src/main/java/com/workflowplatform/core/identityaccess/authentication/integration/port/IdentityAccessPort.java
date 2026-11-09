package com.workflowplatform.core.identityaccess.authentication.integration.port;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface IdentityAccessPort {

    Optional<AccountInfo> findByEmail(String email);

    Optional<AccountInfo> findById(UUID userId);

    void markLogin(UUID userId, Instant now);

    void markEmailVerified(UUID userId);

    Set<String> rolesOf(UUID userId);

    Set<UUID> teamIdsOf(UUID userId);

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