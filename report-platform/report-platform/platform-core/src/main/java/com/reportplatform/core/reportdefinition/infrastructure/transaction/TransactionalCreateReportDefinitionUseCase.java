package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.CreateReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.CreateReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalCreateReportDefinitionUseCase implements CreateReportDefinitionUseCase {
    private final CreateReportDefinitionUseCase delegate;
    public TransactionalCreateReportDefinitionUseCase(CreateReportDefinitionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ReportDefinitionView execute(CreateReportDefinitionCommand c) { return delegate.execute(c); }
}
