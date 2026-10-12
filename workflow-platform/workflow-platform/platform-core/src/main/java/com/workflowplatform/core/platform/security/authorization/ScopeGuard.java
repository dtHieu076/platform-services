package com.workflowplatform.core.platform.security.authorization;

import com.workflowplatform.core.shared.security.ActorContextPort;
import java.util.UUID;

public final class ScopeGuard {

    private final ActorContextPort actorContext;

    public ScopeGuard(ActorContextPort actorContext) {
        this.actorContext = actorContext;
    }

    public void requireAuthenticated() {
        actorContext.requireCurrentActor();
    }

    public void checkEnvironmentAccess(UUID environmentId) {
        requireAuthenticated();
    }

    public void checkTeamAccess(UUID teamId) {
        requireAuthenticated();
    }
}