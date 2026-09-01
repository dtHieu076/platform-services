package com.workflowplatform.core.backgroundjob.application.result;

public record BackgroundJobPageView(java.util.List<BackgroundJobDetails> items, long totalItems, int page, int pageSize) {}
