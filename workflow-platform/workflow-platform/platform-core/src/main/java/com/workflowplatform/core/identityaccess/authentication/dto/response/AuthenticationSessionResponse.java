package com.workflowplatform.core.identityaccess.authentication.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record AuthenticationSessionResponse(
        String accessToken,
        Instant accessTokenExpiresAt,
        @JsonIgnore String rawRefreshToken,
        Instant refreshTokenExpiresAt,
        UUID userId,
        String email,
        String displayName,
        UUID organizationId,
        String organizationName,
        UUID defaultEnvironmentId,
        String defaultEnvironmentName,
        Set<String> roles,
        Set<UUID> teamIds,
        boolean mustChangePassword,
        List<AvailableOrganization> availableOrganizations) {

    public AuthenticationSessionResponse {
        availableOrganizations = availableOrganizations == null ? List.of() : List.copyOf(availableOrganizations);
    }

    public record AvailableOrganization(UUID id, String name, String slug, String role) {
    }
}