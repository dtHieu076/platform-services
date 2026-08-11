package com.reportplatform.core.template.infrastructure.transaction;

import com.reportplatform.core.template.application.command.PublishTemplateVersionCommand;
import com.reportplatform.core.template.application.port.in.PublishTemplateVersionUseCase;
import com.reportplatform.core.template.application.view.TemplateView;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalPublishTemplateVersionUseCase implements PublishTemplateVersionUseCase {
    private final PublishTemplateVersionUseCase delegate;
    public TransactionalPublishTemplateVersionUseCase(PublishTemplateVersionUseCase d) {
        this.delegate = Objects.requireNonNull(d);
    }
    @Override @Transactional
    public TemplateView execute(PublishTemplateVersionCommand c) { return delegate.execute(c); }
}
