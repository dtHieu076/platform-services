package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.ChangeDefinitionStatusCommand;
import com.reportplatform.core.reportdefinition.application.port.in.ChangeDefinitionStatusUseCase;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalChangeDefinitionStatusUseCase implements ChangeDefinitionStatusUseCase {
    private final ChangeDefinitionStatusUseCase delegate;
    public TransactionalChangeDefinitionStatusUseCase(ChangeDefinitionStatusUseCase d) {
        this.delegate = Objects.requireNonNull(d);
    }
    @Override @Transactional
    public ReportDefinitionView execute(ChangeDefinitionStatusCommand c) { return delegate.execute(c); }
}
