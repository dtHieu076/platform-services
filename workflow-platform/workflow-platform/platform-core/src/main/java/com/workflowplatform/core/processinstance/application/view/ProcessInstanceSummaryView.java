package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstanceSummaryView(java.util.UUID id, String status, int activeElementsCount, int openIncidentsCount, java.time.Instant endTime) {}
