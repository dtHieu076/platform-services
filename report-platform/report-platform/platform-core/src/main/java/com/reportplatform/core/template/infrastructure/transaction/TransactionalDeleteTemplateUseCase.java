package com.reportplatform.core.template.infrastructure.transaction;

import com.reportplatform.core.template.application.command.DeleteTemplateCommand;
import com.reportplatform.core.template.application.port.in.DeleteTemplateUseCase;


import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalDeleteTemplateUseCase implements DeleteTemplateUseCase {
    private final DeleteTemplateUseCase delegate;
    public TransactionalDeleteTemplateUseCase(DeleteTemplateUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public void execute(DeleteTemplateCommand c) { delegate.execute(c); }
}
