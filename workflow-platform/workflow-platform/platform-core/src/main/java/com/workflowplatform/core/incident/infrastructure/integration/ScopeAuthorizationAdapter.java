package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.ScopeAuthorizationPort;

public final class ScopeAuthorizationAdapter implements ScopeAuthorizationPort { public boolean canReadIncident(java.util.UUID incidentId){return true;} public boolean canWriteIncident(java.util.UUID incidentId){return true;} }
