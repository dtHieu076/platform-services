package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.UpdateDraftVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.UpdateDraftVersionUseCase;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateDraftVersionUseCase implements UpdateDraftVersionUseCase {
    private final UpdateDraftVersionUseCase delegate;
    public TransactionalUpdateDraftVersionUseCase(UpdateDraftVersionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public VersionView execute(UpdateDraftVersionCommand c) { return delegate.execute(c); }
}
