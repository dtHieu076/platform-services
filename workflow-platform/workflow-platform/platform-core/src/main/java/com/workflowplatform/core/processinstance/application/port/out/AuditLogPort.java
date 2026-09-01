package com.workflowplatform.core.processinstance.application.port.out;

public interface AuditLogPort {
    void record(String action, java.util.UUID resourceId, String reason, java.util.UUID actorId);
}
