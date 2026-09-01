package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.port.in.CancelBackgroundJobUseCase;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

public final class TransactionalCancelBackgroundJobUseCase implements CancelBackgroundJobUseCase {
    private final CancelBackgroundJobUseCase delegate;
    public TransactionalCancelBackgroundJobUseCase(CancelBackgroundJobUseCase delegate) { this.delegate = delegate; }
    @Transactional
    public void cancel(UUID id) { delegate.cancel(id); }
}
