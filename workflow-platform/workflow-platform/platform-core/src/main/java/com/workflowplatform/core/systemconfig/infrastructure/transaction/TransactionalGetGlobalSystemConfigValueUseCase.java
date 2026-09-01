package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.port.in.GetGlobalSystemConfigValueUseCase;
import com.workflowplatform.core.systemconfig.application.query.GetGlobalSystemConfigValueQuery;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalGetGlobalSystemConfigValueUseCase implements GetGlobalSystemConfigValueUseCase {
    private final GetGlobalSystemConfigValueUseCase delegate;

    public TransactionalGetGlobalSystemConfigValueUseCase(GetGlobalSystemConfigValueUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> execute(GetGlobalSystemConfigValueQuery query) {
        return delegate.execute(query);
    }
}
