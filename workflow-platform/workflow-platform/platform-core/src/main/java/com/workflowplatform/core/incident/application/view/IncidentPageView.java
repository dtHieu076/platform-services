package com.workflowplatform.core.incident.application.view;

public record IncidentPageView(java.util.List<IncidentListItemView> items, long totalItems, int page, int pageSize) {}
