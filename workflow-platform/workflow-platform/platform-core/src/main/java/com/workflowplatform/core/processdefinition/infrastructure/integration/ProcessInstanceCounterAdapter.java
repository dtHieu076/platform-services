package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessInstanceCounterPort;

public final class ProcessInstanceCounterAdapter implements ProcessInstanceCounterPort { public long countRunningByDefinitionId(java.util.UUID processDefinitionId) { return 0; } public long countOpenIncidentsByDefinitionId(java.util.UUID processDefinitionId) { return 0; } }
