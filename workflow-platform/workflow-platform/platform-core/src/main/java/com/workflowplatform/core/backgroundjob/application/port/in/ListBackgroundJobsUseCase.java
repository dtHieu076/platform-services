package com.workflowplatform.core.backgroundjob.application.port.in;

import com.workflowplatform.core.backgroundjob.application.query.ListBackgroundJobsQuery;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobPageView;

public interface ListBackgroundJobsUseCase {
    BackgroundJobPageView execute(ListBackgroundJobsQuery input);
}
