package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstancePageView(java.util.List<ProcessInstanceListItemView> items, long totalItems, int page, int pageSize) {}
