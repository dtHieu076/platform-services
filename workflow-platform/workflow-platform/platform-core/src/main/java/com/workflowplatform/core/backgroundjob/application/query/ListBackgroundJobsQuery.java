package com.workflowplatform.core.backgroundjob.application.query;

public record ListBackgroundJobsQuery(int page, int pageSize, String status, String jobType, String createdByEmail, java.time.Instant createdAfter, java.time.Instant createdBefore, String sortBy, String sortDir) {}
