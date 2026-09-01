package com.workflowplatform.core.backgroundjob.application.query;

public record ListBackgroundJobItemsQuery(java.util.UUID jobId, int page, int pageSize, String status) {}
