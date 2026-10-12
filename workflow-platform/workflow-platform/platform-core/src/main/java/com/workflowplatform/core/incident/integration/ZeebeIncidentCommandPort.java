package com.workflowplatform.core.incident.integration;

public interface ZeebeIncidentCommandPort {
  void resolveIncident(Long zeebeIncidentKey);
}
