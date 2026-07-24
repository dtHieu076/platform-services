package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.port.in.ListJobsUseCase;
import com.reportplatform.core.job.application.port.out.ReportJobReadModel;
import com.reportplatform.core.job.application.query.ListJobsQuery;
import com.reportplatform.core.job.application.view.JobSummaryView;
import com.reportplatform.core.job.application.view.PageView;

import java.util.Objects;

public final class ListJobsUseCaseImpl implements ListJobsUseCase {

    private final ReportJobReadModel readModel;

    public ListJobsUseCaseImpl(ReportJobReadModel rm) { this.readModel = Objects.requireNonNull(rm); }

    @Override
    public PageView<JobSummaryView> execute(ListJobsQuery q) {
        return readModel.searchJobs(Objects.requireNonNull(q, "query"));
    }
}
