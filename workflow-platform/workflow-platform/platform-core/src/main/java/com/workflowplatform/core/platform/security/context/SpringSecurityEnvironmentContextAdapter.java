package com.workflowplatform.core.platform.security.context;

import java.util.Optional;

import com.workflowplatform.core.shared.application.context.EnvironmentContextPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.domain.valueobject.EnvironmentId;

/**
 * Resolves environment from an authenticated service actor.
 * User-selected request environments remain the responsibility of a dedicated request adapter.
 */
public final class SpringSecurityEnvironmentContextAdapter implements EnvironmentContextPort {
    private final ActorContextPort actorContext;

    public SpringSecurityEnvironmentContextAdapter(ActorContextPort actorContext) {
        this.actorContext = actorContext;
    }

    @Override
    public Optional<EnvironmentId> findCurrentEnvironment() {
        return actorContext.findCurrentActor()
                .flatMap(actor -> actor.optionalEnvironmentId())
                .map(EnvironmentId::of);
    }
}
