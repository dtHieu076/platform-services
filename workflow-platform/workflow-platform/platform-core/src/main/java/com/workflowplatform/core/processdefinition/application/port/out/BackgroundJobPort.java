package com.workflowplatform.core.processdefinition.application.port.out;

public interface BackgroundJobPort {
    java.util.UUID enqueueMigration(java.util.UUID processDefinitionId, int targetVersion, String reason, java.util.UUID actorId);
}
