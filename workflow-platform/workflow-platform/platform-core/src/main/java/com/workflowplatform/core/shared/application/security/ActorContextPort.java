package com.workflowplatform.core.shared.application.security;

import java.util.Optional;

/**
 * Technology-neutral access to the actor bound to the current execution.
 * Absence means that no authenticated actor is bound. It must not silently become SYSTEM.
 */
public interface ActorContextPort {
    Optional<ActorPrincipal> findCurrentActor();

    default ActorPrincipal currentActor() {
        return requireCurrentActor();
    }

    default ActorPrincipal requireCurrentActor() {
        return findCurrentActor().orElseThrow(() -> new IllegalStateException("AUTHENTICATED_ACTOR_REQUIRED"));
    }
}
