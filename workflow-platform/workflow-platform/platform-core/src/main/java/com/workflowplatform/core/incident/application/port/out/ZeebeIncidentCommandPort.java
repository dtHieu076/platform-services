package com.workflowplatform.core.incident.application.port.out;

public interface ZeebeIncidentCommandPort { void resolveIncident(Long zeebeIncidentKey); }
