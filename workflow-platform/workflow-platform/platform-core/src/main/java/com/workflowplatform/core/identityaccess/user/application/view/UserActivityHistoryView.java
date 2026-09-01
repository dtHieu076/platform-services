package com.workflowplatform.core.identityaccess.user.application.view;

public record UserActivityHistoryView(java.util.List<String> items, long totalItems, int page, int pageSize) {}
