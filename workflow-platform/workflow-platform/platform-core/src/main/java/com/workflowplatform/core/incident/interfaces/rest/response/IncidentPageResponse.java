package com.workflowplatform.core.incident.interfaces.rest.response;

public record IncidentPageResponse(java.util.List<IncidentListItemResponse> items, long totalItems, int page, int pageSize) {}
