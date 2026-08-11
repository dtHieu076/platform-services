package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.DeleteVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.DeleteVersionUseCase;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalDeleteVersionUseCase implements DeleteVersionUseCase {
    private final DeleteVersionUseCase delegate;
    public TransactionalDeleteVersionUseCase(DeleteVersionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public void execute(DeleteVersionCommand c) { delegate.execute(c); }
}
