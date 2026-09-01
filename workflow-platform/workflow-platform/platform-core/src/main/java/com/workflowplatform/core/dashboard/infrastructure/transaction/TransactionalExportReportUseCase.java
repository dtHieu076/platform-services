package com.workflowplatform.core.dashboard.infrastructure.transaction;

import com.workflowplatform.core.dashboard.application.command.ExportReportCommand;
import com.workflowplatform.core.dashboard.application.port.in.ExportReportUseCase;
import com.workflowplatform.core.dashboard.application.view.ExportReportView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalExportReportUseCase implements ExportReportUseCase {
    private final ExportReportUseCase delegate;
    public TransactionalExportReportUseCase(ExportReportUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional public ExportReportView execute(ExportReportCommand command) { return delegate.execute(command); }
}
