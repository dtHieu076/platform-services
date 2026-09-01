package com.workflowplatform.core.job.infrastructure.transaction;

import com.workflowplatform.core.job.application.port.in.GetJobByIdUseCase;
import com.workflowplatform.core.job.application.query.GetJobByIdQuery;
import com.workflowplatform.core.job.application.view.JobDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalGetJobByIdUseCase implements GetJobByIdUseCase {
    private final GetJobByIdUseCase delegate;

    public TransactionalGetJobByIdUseCase(GetJobByIdUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public JobDetailView execute(GetJobByIdQuery query) {
        return delegate.execute(query);
    }
}
