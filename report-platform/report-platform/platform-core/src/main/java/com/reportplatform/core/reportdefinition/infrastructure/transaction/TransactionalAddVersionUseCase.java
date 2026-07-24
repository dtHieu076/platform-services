package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.AddVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AddVersionUseCase;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalAddVersionUseCase implements AddVersionUseCase {
    private final AddVersionUseCase delegate;
    public TransactionalAddVersionUseCase(AddVersionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public VersionView execute(AddVersionCommand c) { return delegate.execute(c); }
}
