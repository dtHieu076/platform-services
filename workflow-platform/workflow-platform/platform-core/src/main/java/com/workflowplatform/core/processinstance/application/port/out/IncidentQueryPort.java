package com.workflowplatform.core.processinstance.application.port.out;

public interface IncidentQueryPort {
    java.util.List<com.workflowplatform.core.processinstance.application.view.ProcessInstanceIncidentView> openIncidents(java.util.UUID processInstanceId); long countOpenIncidents(java.util.UUID processInstanceId);
}
