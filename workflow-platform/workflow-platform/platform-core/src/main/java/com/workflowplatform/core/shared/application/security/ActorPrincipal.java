package com.workflowplatform.core.shared.application.security;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record ActorPrincipal(
        ActorType actorType,
        UUID actorId,
        String email,
        UUID environmentId,
        Set<String> roles,
        Set<UUID> teamScopeIds) implements ScopedPrincipal {

    public ActorPrincipal {
        actorType = Objects.requireNonNull(actorType, "actorType");
        email = normalizeNullable(email);
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        teamScopeIds = teamScopeIds == null ? Set.of() : Set.copyOf(teamScopeIds);

        if (actorType == ActorType.SYSTEM) {
            if (actorId != null || email != null || environmentId != null || !roles.isEmpty() || !teamScopeIds.isEmpty()) {
                throw new IllegalArgumentException("SYSTEM_ACTOR_MUST_NOT_CONTAIN_IDENTITY_SCOPE");
            }
        } else if (actorId == null) {
            throw new IllegalArgumentException("ACTOR_ID_REQUIRED");
        }

        if (actorType == ActorType.SERVICE && environmentId == null) {
            throw new IllegalArgumentException("SERVICE_ACTOR_ENVIRONMENT_REQUIRED");
        }
    }

    /** Compatibility constructor for existing user/system callers during parallel migration. */
    public ActorPrincipal(
            ActorType actorType,
            UUID actorId,
            String email,
            Set<String> roles,
            Set<UUID> teamScopeIds) {
        this(actorType, actorId, email, null, roles, teamScopeIds);
    }

    public static ActorPrincipal user(
            UUID actorId,
            String email,
            Set<String> roles,
            Set<UUID> teamScopeIds) {
        return new ActorPrincipal(ActorType.USER, actorId, email, null, roles, teamScopeIds);
    }

    public static ActorPrincipal service(UUID serviceId, UUID environmentId, Set<String> capabilities) {
        return new ActorPrincipal(ActorType.SERVICE, serviceId, null, environmentId, capabilities, Set.of());
    }

    public static ActorPrincipal system() {
        return new ActorPrincipal(ActorType.SYSTEM, null, null, null, Set.of(), Set.of());
    }

    @Override
    public UUID id() {
        return actorId;
    }

    public Optional<UUID> optionalEnvironmentId() {
        return Optional.ofNullable(environmentId);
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

    private static String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
