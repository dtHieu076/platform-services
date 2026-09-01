package com.workflowplatform.core.backgroundjob.infrastructure.integration;

import com.workflowplatform.core.backgroundjob.application.port.out.CurrentActorEmailPort;

public final class CurrentActorEmailAdapter implements CurrentActorEmailPort {
    public String requireEmail(){ return "system@workflowplatform.local"; }
}
