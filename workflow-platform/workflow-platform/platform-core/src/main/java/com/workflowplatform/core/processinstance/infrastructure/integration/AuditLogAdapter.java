package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.AuditLogPort;

public final class AuditLogAdapter implements AuditLogPort { public void record(String action, java.util.UUID resourceId, String reason, java.util.UUID actorId){} }
