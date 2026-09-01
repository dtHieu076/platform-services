package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.IncidentQueryPort;

public final class IncidentQueryAdapter implements IncidentQueryPort { public java.util.List<com.workflowplatform.core.processinstance.application.view.ProcessInstanceIncidentView> openIncidents(java.util.UUID processInstanceId){return java.util.List.of();} public long countOpenIncidents(java.util.UUID processInstanceId){return 0;} }
