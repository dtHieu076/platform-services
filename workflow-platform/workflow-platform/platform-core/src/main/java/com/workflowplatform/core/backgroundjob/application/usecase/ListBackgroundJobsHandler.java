package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.port.in.ListBackgroundJobsUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobQueryPort;
import com.workflowplatform.core.backgroundjob.application.query.ListBackgroundJobsQuery;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobPageView;

public final class ListBackgroundJobsHandler implements ListBackgroundJobsUseCase {
    private final BackgroundJobQueryPort query;
    public ListBackgroundJobsHandler(BackgroundJobQueryPort query) { this.query = query; }
    public BackgroundJobPageView execute(ListBackgroundJobsQuery input) { return query.list(input); }
}
