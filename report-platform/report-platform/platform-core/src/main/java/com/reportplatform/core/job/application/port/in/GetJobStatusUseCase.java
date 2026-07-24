package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.query.GetJobStatusQuery;
import com.reportplatform.core.job.application.view.JobStatusView;

public interface GetJobStatusUseCase {
    JobStatusView execute(GetJobStatusQuery query);
}
