package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstanceHistoryView(java.util.UUID instanceId, String processKey, String businessKey, java.time.Instant startTime, java.time.Instant endTime, String status, java.util.List<ProcessInstanceElementView> elementHistory, java.util.List<ProcessInstanceVariableView> variableHistory, java.util.List<ProcessInstanceIncidentView> incidentHistory, java.util.List<String> adminActions) {}
