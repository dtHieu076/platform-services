package com.workflowplatform.core.platform.security.context;

import com.workflowplatform.core.shared.context.EnvironmentContextPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.valueobject.EnvironmentId;
import java.util.Optional;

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
