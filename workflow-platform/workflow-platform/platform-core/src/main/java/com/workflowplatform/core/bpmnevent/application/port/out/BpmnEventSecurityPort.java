package com.workflowplatform.core.bpmnevent.application.port.out;

public interface BpmnEventSecurityPort {
    void requireAuthenticatedPrincipal();
}
