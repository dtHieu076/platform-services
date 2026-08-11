package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.DeprecateFieldCommand;
import com.reportplatform.core.reportdefinition.application.port.in.DeprecateFieldUseCase;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalDeprecateFieldUseCase implements DeprecateFieldUseCase {
    private final DeprecateFieldUseCase delegate;
    public TransactionalDeprecateFieldUseCase(DeprecateFieldUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public VersionView execute(DeprecateFieldCommand c) { return delegate.execute(c); }
}
