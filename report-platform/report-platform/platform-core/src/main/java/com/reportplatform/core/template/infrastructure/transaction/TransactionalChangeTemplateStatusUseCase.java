package com.reportplatform.core.template.infrastructure.transaction;

import com.reportplatform.core.template.application.command.ChangeTemplateStatusCommand;
import com.reportplatform.core.template.application.port.in.ChangeTemplateStatusUseCase;
import com.reportplatform.core.template.application.view.TemplateView;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalChangeTemplateStatusUseCase implements ChangeTemplateStatusUseCase {
    private final ChangeTemplateStatusUseCase delegate;
    public TransactionalChangeTemplateStatusUseCase(ChangeTemplateStatusUseCase d) {
        this.delegate = Objects.requireNonNull(d);
    }
    @Override @Transactional
    public TemplateView execute(ChangeTemplateStatusCommand c) { return delegate.execute(c); }
}
