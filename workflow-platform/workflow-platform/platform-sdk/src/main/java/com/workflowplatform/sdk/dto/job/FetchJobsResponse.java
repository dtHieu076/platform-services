package com.workflowplatform.sdk.dto.job;

import java.util.List;

/**
 * Response body for {@code GET /api/v1/sdk/jobs/fetch} (US-044).
 *
 * <p>
 * {@link #getFetchedCount()} may be zero when the long-poll window
 * expires with no jobs available — this is normal and not an error.
 */
public class FetchJobsResponse {

    private List<ActivatedJob> jobs;
    private Integer fetchedCount;

    public FetchJobsResponse() {
    }

    public List<ActivatedJob> getJobs() {
        return jobs;
    }

    public void setJobs(List<ActivatedJob> jobs) {
        this.jobs = jobs;
    }

    public Integer getFetchedCount() {
        return fetchedCount;
    }

    public void setFetchedCount(Integer fetchedCount) {
        this.fetchedCount = fetchedCount;
    }
}