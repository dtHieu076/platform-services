package com.reportplatform.core.template.infrastructure.transaction;

import com.reportplatform.core.template.application.command.UploadTemplateCommand;
import com.reportplatform.core.template.application.port.in.UploadTemplateUseCase;
import com.reportplatform.core.template.application.view.TemplateView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUploadTemplateUseCase implements UploadTemplateUseCase {
    private final UploadTemplateUseCase delegate;
    public TransactionalUploadTemplateUseCase(UploadTemplateUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public TemplateView execute(UploadTemplateCommand c) { return delegate.execute(c); }
}
