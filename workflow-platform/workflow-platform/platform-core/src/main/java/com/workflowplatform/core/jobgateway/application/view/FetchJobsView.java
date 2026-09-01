package com.workflowplatform.core.jobgateway.application.view;

import java.util.List;

public record FetchJobsView(List<ActivatedJobView> jobs, Integer fetchedCount) {
    public FetchJobsView {
        jobs = jobs == null ? List.of() : List.copyOf(jobs);
        fetchedCount = fetchedCount == null ? jobs.size() : fetchedCount;
    }
}
