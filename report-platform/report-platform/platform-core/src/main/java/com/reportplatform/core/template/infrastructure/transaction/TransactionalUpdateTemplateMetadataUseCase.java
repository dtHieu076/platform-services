package com.reportplatform.core.template.infrastructure.transaction;

import com.reportplatform.core.template.application.command.UpdateTemplateMetadataCommand;
import com.reportplatform.core.template.application.port.in.UpdateTemplateMetadataUseCase;
import com.reportplatform.core.template.application.view.TemplateView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateTemplateMetadataUseCase implements UpdateTemplateMetadataUseCase {
    private final UpdateTemplateMetadataUseCase delegate;
    public TransactionalUpdateTemplateMetadataUseCase(UpdateTemplateMetadataUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public TemplateView execute(UpdateTemplateMetadataCommand c) { return delegate.execute(c); }
}
