package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstancePageResponse(java.util.List<ProcessInstanceListItemResponse> items, long totalItems, int page, int pageSize) {}
