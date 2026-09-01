package com.workflowplatform.core.job.application.port.in;

import com.workflowplatform.core.job.application.query.LookupJobsQuery;
import com.workflowplatform.core.job.application.view.JobLookupView;
import java.util.List;

public interface LookupJobsUseCase {
    List<JobLookupView> execute(LookupJobsQuery query);
}
