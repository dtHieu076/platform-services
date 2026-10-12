package com.workflowplatform.core.processdefinition.integration;

import java.util.UUID;

public interface BackgroundJobPort {

  UUID enqueueMigration(UUID processDefinitionId, int targetVersion, String reason, UUID actorId);
}
