package com.workflowplatform.core.processdefinition.integration;

import java.util.UUID;

public interface ProcessInstanceCounterPort {

  long countRunningByDefinitionId(UUID processDefinitionId);

  long countSuspendedByDefinitionId(UUID processDefinitionId);

  long countOpenIncidentsByDefinitionId(UUID processDefinitionId);

  long countCompletedByDefinitionId(UUID processDefinitionId);
}
