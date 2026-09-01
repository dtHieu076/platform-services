package com.workflowplatform.core.backgroundjob.interfaces.rest.request;

public record ListBackgroundJobsRequest(String status, String jobType, String createdByEmail) {}
