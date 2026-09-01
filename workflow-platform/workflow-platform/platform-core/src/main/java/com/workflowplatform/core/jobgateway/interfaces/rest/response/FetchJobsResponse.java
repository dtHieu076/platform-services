package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.util.List;

public record FetchJobsResponse(List<ActivatedJobResponse> jobs, Integer fetchedCount) {
}
