package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.RenameReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.RenameReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRenameReportDefinitionUseCase implements RenameReportDefinitionUseCase {
    private final RenameReportDefinitionUseCase delegate;
    public TransactionalRenameReportDefinitionUseCase(RenameReportDefinitionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ReportDefinitionView execute(RenameReportDefinitionCommand c) { return delegate.execute(c); }
}
