package com.workflowplatform.core.shared.security;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record ActorPrincipal(
        ActorType actorType,
        UUID actorId,
        String email,
        UUID environmentId,
        UUID organizationId,
        Set<String> roles,
        Set<UUID> teamScopeIds)
        implements ScopedPrincipal {

    public ActorPrincipal {
        actorType = Objects.requireNonNull(actorType, "actorType");
        email = normalizeNullable(email);
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        teamScopeIds = teamScopeIds == null ? Set.of() : Set.copyOf(teamScopeIds);

        if (actorType == ActorType.SYSTEM) {
            if (actorId != null
                    || email != null
                    || environmentId != null
                    || organizationId != null
                    || !roles.isEmpty()
                    || !teamScopeIds.isEmpty()) {
                throw new IllegalArgumentException("SYSTEM_ACTOR_MUST_NOT_CONTAIN_IDENTITY_SCOPE");
            }
        } else if (actorId == null) {
            throw new IllegalArgumentException("ACTOR_ID_REQUIRED");
        }

        if (actorType == ActorType.SERVICE && environmentId == null) {
            throw new IllegalArgumentException("SERVICE_ACTOR_ENVIRONMENT_REQUIRED");
        }
    }

    public static ActorPrincipal user(
            UUID actorId,
            String email,
            UUID organizationId,
            Set<String> roles,
            Set<UUID> teamScopeIds) {
        return new ActorPrincipal(
                ActorType.USER, actorId, email, null, organizationId, roles, teamScopeIds);
    }

    public static ActorPrincipal userWithEnvironment(
            UUID actorId,
            String email,
            UUID environmentId,
            UUID organizationId,
            Set<String> roles,
            Set<UUID> teamScopeIds) {
        return new ActorPrincipal(
                ActorType.USER, actorId, email, environmentId, organizationId, roles, teamScopeIds);
    }

    public static ActorPrincipal service(
            UUID serviceId, UUID environmentId, UUID organizationId, Set<String> capabilities) {
        return new ActorPrincipal(
                ActorType.SERVICE, serviceId, null, environmentId, organizationId, capabilities, Set.of());
    }

    public static ActorPrincipal system() {
        return new ActorPrincipal(ActorType.SYSTEM, null, null, null, null, Set.of(), Set.of());
    }

    @Override
    public UUID id() {
        return actorId;
    }

    public Optional<UUID> optionalEnvironmentId() {
        return Optional.ofNullable(environmentId);
    }

    public Optional<UUID> optionalOrganizationId() {
        return Optional.ofNullable(organizationId);
    }

    public boolean isUser() {
        return actorType == ActorType.USER;
    }

    public boolean isService() {
        return actorType == ActorType.SERVICE;
    }

    public boolean isSystem() {
        return actorType == ActorType.SYSTEM;
    }

    public ActorPrincipal withOrganization(UUID nextOrganizationId) {
        return new ActorPrincipal(
                actorType, actorId, email, environmentId, nextOrganizationId, roles, teamScopeIds);
    }

    public ActorPrincipal withEnvironment(UUID nextEnvironmentId) {
        return new ActorPrincipal(
                actorType, actorId, email, nextEnvironmentId, organizationId, roles, teamScopeIds);
    }

    private static String normalizeNullable(String value) {
        if (value == null || value.isBlank())
            return null;
        return value.trim();
    }
}