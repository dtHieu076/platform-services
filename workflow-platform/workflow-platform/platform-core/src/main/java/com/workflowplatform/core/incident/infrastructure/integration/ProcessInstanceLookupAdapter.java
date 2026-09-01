package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.ProcessInstanceLookupPort;

public final class ProcessInstanceLookupAdapter implements ProcessInstanceLookupPort { public boolean belongsToEnvironment(java.util.UUID processInstanceId, java.util.UUID environmentId){return true;} }
