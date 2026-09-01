package com.workflowplatform.core.backgroundjob.interfaces.rest.response;

public record BackgroundJobPageResponse(java.util.List<BackgroundJobDetailsResponse> items, long totalItems, int page, int pageSize) {}
