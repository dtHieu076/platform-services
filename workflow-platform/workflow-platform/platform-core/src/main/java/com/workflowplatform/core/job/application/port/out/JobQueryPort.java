package com.workflowplatform.core.job.application.port.out;

import com.workflowplatform.core.job.application.query.GetJobByIdQuery;
import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.application.query.LookupJobsQuery;
import com.workflowplatform.core.job.application.view.JobDetailView;
import com.workflowplatform.core.job.application.view.JobLookupView;
import com.workflowplatform.core.job.application.view.JobPageView;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface JobQueryPort {
    JobPageView list(UUID environmentId, ListJobsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds);

    Optional<JobDetailView> getById(UUID environmentId, GetJobByIdQuery query, boolean platformAdmin,
            Set<UUID> scopedTeamIds);

    List<JobLookupView> lookup(UUID environmentId, LookupJobsQuery query, boolean platformAdmin,
            Set<UUID> scopedTeamIds);
}
