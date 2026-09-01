package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.port.in.BackgroundJobLifecycleUseCase;
import com.workflowplatform.core.backgroundjob.application.result.ClaimedBackgroundJob;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalBackgroundJobLifecycleUseCase implements BackgroundJobLifecycleUseCase {
    private final BackgroundJobLifecycleUseCase delegate;

    public TransactionalBackgroundJobLifecycleUseCase(BackgroundJobLifecycleUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public Optional<ClaimedBackgroundJob> claimNext(BackgroundJobType type) {
        return delegate.claimNext(type);
    }

    @Override
    @Transactional
    public void complete(UUID id, Map<String, Object> result, Integer processedCount) {
        delegate.complete(id, result, processedCount);
    }

    @Override
    @Transactional
    public void fail(UUID id, String errorMessage) {
        delegate.fail(id, errorMessage);
    }
}
