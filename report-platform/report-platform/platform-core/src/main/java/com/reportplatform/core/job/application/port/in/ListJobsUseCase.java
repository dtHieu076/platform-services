package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.query.ListJobsQuery;
import com.reportplatform.core.job.application.view.JobSummaryView;
import com.reportplatform.core.job.application.view.PageView;

public interface ListJobsUseCase {
    PageView<JobSummaryView> execute(ListJobsQuery query);
}
