package com.workflowplatform.core.integration.infrastructure.security;

import com.workflowplatform.core.integration.application.port.out.CurrentActorPort;
import java.util.UUID;

public final class CurrentActorAdapter implements CurrentActorPort {
    public UUID currentActorId() { return new UUID(0L, 0L); }
}
