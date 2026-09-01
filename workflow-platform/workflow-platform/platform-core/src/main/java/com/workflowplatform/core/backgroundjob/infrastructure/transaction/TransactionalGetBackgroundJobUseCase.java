package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.port.in.GetBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobDetails;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

public final class TransactionalGetBackgroundJobUseCase implements GetBackgroundJobUseCase {
    private final GetBackgroundJobUseCase delegate;
    public TransactionalGetBackgroundJobUseCase(GetBackgroundJobUseCase delegate) { this.delegate = delegate; }
    @Transactional(readOnly = true)
    public BackgroundJobDetails getById(UUID id) { return delegate.getById(id); }
}
