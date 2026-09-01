package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceSummaryResponse(java.util.UUID id, String status, int activeElementsCount, int openIncidentsCount, java.time.Instant endTime) {}
