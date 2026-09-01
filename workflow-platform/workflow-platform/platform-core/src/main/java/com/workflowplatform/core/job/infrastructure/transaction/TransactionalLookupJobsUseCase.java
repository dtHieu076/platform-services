package com.workflowplatform.core.job.infrastructure.transaction;

import com.workflowplatform.core.job.application.port.in.LookupJobsUseCase;
import com.workflowplatform.core.job.application.query.LookupJobsQuery;
import com.workflowplatform.core.job.application.view.JobLookupView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalLookupJobsUseCase implements LookupJobsUseCase {
    private final LookupJobsUseCase delegate;

    public TransactionalLookupJobsUseCase(LookupJobsUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobLookupView> execute(LookupJobsQuery query) {
        return delegate.execute(query);
    }
}
