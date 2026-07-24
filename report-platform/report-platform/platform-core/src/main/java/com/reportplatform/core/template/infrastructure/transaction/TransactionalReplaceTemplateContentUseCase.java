package com.reportplatform.core.template.infrastructure.transaction;

import com.reportplatform.core.template.application.command.ReplaceTemplateContentCommand;
import com.reportplatform.core.template.application.port.in.ReplaceTemplateContentUseCase;
import com.reportplatform.core.template.application.view.TemplateView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalReplaceTemplateContentUseCase implements ReplaceTemplateContentUseCase {
    private final ReplaceTemplateContentUseCase delegate;
    public TransactionalReplaceTemplateContentUseCase(ReplaceTemplateContentUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public TemplateView execute(ReplaceTemplateContentCommand c) { return delegate.execute(c); }
}
