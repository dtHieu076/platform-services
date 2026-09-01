package com.workflowplatform.core.identityaccess.user.interfaces.rest.response;

public record UserActivityHistoryResponse(java.util.List<String> items, long totalItems, int page, int pageSize) {}
