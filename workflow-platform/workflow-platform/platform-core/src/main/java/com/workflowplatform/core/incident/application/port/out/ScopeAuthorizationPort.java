package com.workflowplatform.core.incident.application.port.out;

public interface ScopeAuthorizationPort { boolean canReadIncident(java.util.UUID incidentId); boolean canWriteIncident(java.util.UUID incidentId); }
