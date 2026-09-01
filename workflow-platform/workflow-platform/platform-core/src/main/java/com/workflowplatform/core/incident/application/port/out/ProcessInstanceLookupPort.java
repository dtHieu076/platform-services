package com.workflowplatform.core.incident.application.port.out;

public interface ProcessInstanceLookupPort { boolean belongsToEnvironment(java.util.UUID processInstanceId, java.util.UUID environmentId); }
