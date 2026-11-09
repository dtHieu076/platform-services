package com.workflowplatform.core.identityaccess.authentication.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AuthenticationContracts {

    private AuthenticationContracts() {
    }

    public record LocalLoginRequest(
            @NotBlank(message = "Email không được để trống") @Email(message = "Email không đúng định dạng") @Size(max = 254) String email,
            @NotBlank(message = "Mật khẩu không được để trống") String password) {
    }

    public record GoogleLoginRequest(String idToken) {
    }

    public record SwitchOrganizationRequest(
            @NotNull(message = "organizationId is required") UUID organizationId) {
    }

    public record LogoutResponse(boolean loggedOut) {
    }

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
}