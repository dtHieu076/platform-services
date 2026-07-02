package com.yourplatform.sdk.model.response;

import java.util.List;

public class FetchJobsResponse {
    private List<ActivatedJob> jobs;
    private Integer fetchedCount;

    public FetchJobsResponse() {}

    public List<ActivatedJob> getJobs() { return jobs; }
    public void setJobs(List<ActivatedJob> jobs) { this.jobs = jobs; }
    public Integer getFetchedCount() { return fetchedCount; }
    public void setFetchedCount(Integer fetchedCount) { this.fetchedCount = fetchedCount; }
}
