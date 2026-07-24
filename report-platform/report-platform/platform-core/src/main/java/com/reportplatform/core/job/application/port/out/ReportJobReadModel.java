package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.application.query.ListDeadLettersQuery;
import com.reportplatform.core.job.application.query.ListJobsQuery;
import com.reportplatform.core.job.application.view.DeadLetterView;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.application.view.JobSummaryView;
import com.reportplatform.core.job.application.view.PageView;
import com.reportplatform.core.job.domain.model.JobId;

import java.util.Optional;

public interface ReportJobReadModel {
    Optional<JobStatusView> findStatus(JobId jobId);
    PageView<JobSummaryView> searchJobs(ListJobsQuery query);
    PageView<DeadLetterView> searchDeadLetters(ListDeadLettersQuery query);
}
