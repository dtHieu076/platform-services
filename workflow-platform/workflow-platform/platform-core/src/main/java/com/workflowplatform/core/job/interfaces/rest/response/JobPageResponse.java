package com.workflowplatform.core.job.interfaces.rest.response;

import java.util.List;

public record JobPageResponse(List<JobListItemResponse> items, long totalItems, int page, int pageSize) {
}
