package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.BackgroundJobPort;

public final class BackgroundJobAdapter implements BackgroundJobPort { public java.util.UUID enqueueMigration(java.util.UUID processDefinitionId, int targetVersion, String reason, java.util.UUID actorId) { return java.util.UUID.randomUUID(); } }
