package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.port.in.ListEnvironmentsUseCase;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListEnvironmentsUseCase implements ListEnvironmentsUseCase {
    private final ListEnvironmentsUseCase delegate;

    public TransactionalListEnvironmentsUseCase(ListEnvironmentsUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnvironmentView> execute() {
        return delegate.execute();
    }
}
