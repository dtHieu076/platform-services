package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.port.in.GetBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobDetails;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGetBackgroundJobUseCase
        implements GetBackgroundJobUseCase {

    private final GetBackgroundJobUseCase delegate;

    public TransactionalGetBackgroundJobUseCase(
            GetBackgroundJobUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional(readOnly = true)
    public BackgroundJobDetails getById(UUID id) {
        return delegate.getById(id);
    }
}