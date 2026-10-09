package com.workflowplatform.core.incident.application.view;

import java.util.List;

public record IncidentPageView(
    List<IncidentListItemView> items, long totalItems, int page, int pageSize) {}
