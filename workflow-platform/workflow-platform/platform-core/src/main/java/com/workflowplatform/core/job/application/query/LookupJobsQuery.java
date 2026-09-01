package com.workflowplatform.core.job.application.query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public record LookupJobsQuery(String environment, Collection<UUID> jobIds) {

    public LookupJobsQuery {
        jobIds = jobIds == null ? List.of() : List.copyOf(jobIds);
    }
}
