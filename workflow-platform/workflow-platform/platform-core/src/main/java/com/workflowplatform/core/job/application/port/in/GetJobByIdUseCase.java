package com.workflowplatform.core.job.application.port.in;

import com.workflowplatform.core.job.application.query.GetJobByIdQuery;
import com.workflowplatform.core.job.application.view.JobDetailView;

public interface GetJobByIdUseCase {
    JobDetailView execute(GetJobByIdQuery query);
}
