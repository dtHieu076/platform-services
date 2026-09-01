package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.port.in.QuerySystemLogsUseCase;
import com.workflowplatform.core.systemconfig.application.query.SystemLogQuery;
import com.workflowplatform.core.systemconfig.application.view.SystemLogPage;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalQuerySystemLogsUseCase implements QuerySystemLogsUseCase {
    private final QuerySystemLogsUseCase delegate;

    public TransactionalQuerySystemLogsUseCase(QuerySystemLogsUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public SystemLogPage execute(SystemLogQuery query) {
        return delegate.execute(query);
    }
}
