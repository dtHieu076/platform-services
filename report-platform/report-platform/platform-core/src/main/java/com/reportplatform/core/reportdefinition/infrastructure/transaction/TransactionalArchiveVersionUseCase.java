package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.ArchiveVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.ArchiveVersionUseCase;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalArchiveVersionUseCase implements ArchiveVersionUseCase {
    private final ArchiveVersionUseCase delegate;
    public TransactionalArchiveVersionUseCase(ArchiveVersionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public VersionView execute(ArchiveVersionCommand c) { return delegate.execute(c); }
}
