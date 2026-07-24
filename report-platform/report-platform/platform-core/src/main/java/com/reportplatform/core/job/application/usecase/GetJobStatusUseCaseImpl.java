package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.port.in.GetJobStatusUseCase;
import com.reportplatform.core.job.application.port.out.ReportJobReadModel;
import com.reportplatform.core.job.application.query.GetJobStatusQuery;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.domain.exception.JobNotFoundException;
import com.reportplatform.core.job.domain.model.JobId;

import java.util.Objects;

public final class GetJobStatusUseCaseImpl implements GetJobStatusUseCase {

    private final ReportJobReadModel readModel;

    public GetJobStatusUseCaseImpl(ReportJobReadModel rm) { this.readModel = Objects.requireNonNull(rm); }

    @Override
    public JobStatusView execute(GetJobStatusQuery q) {
        Objects.requireNonNull(q, "query");
        JobId id = JobId.of(q.jobId());
        return readModel.findStatus(id).orElseThrow(() -> new JobNotFoundException(id));
    }
}
