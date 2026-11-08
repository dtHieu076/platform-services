package com.workflowplatform.core.shared.security;

import java.util.Optional;
import java.util.UUID;

public interface ActorContextPort {

    Optional<ActorPrincipal> findCurrentActor();

    default Optional<UUID> findCurrentOrganizationId() {
        return findCurrentActor().flatMap(ActorPrincipal::optionalOrganizationId);
    }

    default Optional<UUID> findCurrentEnvironmentId() {
        return findCurrentActor().flatMap(ActorPrincipal::optionalEnvironmentId);
    }

    default ActorPrincipal currentActor() {
        return requireCurrentActor();
    }

    default ActorPrincipal requireCurrentActor() {
        return findCurrentActor()
                .orElseThrow(() -> new IllegalStateException("AUTHENTICATED_ACTOR_REQUIRED"));
    }

    default UUID requireCurrentOrganizationId() {
        return findCurrentOrganizationId()
                .orElseThrow(() -> new IllegalStateException("ORGANIZATION_CONTEXT_REQUIRED"));
    }
}