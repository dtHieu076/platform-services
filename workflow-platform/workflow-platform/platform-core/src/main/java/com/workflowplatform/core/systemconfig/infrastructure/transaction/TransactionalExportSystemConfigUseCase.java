package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.port.in.ExportSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.query.ExportSystemConfigQuery;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigExportResult;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalExportSystemConfigUseCase implements ExportSystemConfigUseCase {
    private final ExportSystemConfigUseCase delegate;

    public TransactionalExportSystemConfigUseCase(ExportSystemConfigUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public SystemConfigExportResult execute(ExportSystemConfigQuery query) {
        return delegate.execute(query);
    }
}
