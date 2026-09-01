package com.workflowplatform.core.bpmnevent.infrastructure.security;

import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventSecurityPort;

public final class BpmnEventSecurityAdapter implements BpmnEventSecurityPort {
    @Override
    public void requireAuthenticatedPrincipal() {
        // Boundary adapter. Actual authentication is normally enforced by the web/security filter chain.
    }
}
