package com.workflowplatform.core.job.infrastructure.transaction;

import com.workflowplatform.core.job.application.port.in.ListJobsUseCase;
import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.application.view.JobPageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListJobsUseCase implements ListJobsUseCase {
    private final ListJobsUseCase delegate;

    public TransactionalListJobsUseCase(ListJobsUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public JobPageView execute(ListJobsQuery query) {
        return delegate.execute(query);
    }
}
