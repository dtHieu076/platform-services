package com.workflowplatform.core.job.application.port.in;

import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.application.view.JobPageView;

public interface ListJobsUseCase {
    JobPageView execute(ListJobsQuery query);
}
