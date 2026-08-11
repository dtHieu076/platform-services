package com.reportplatform.core.template.infrastructure.transaction;

import com.reportplatform.core.template.application.command.TestRenderTemplateVersionCommand;
import com.reportplatform.core.template.application.port.in.TestRenderTemplateVersionUseCase;
import com.reportplatform.core.template.application.view.TestRenderResultView;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalTestRenderTemplateVersionUseCase implements TestRenderTemplateVersionUseCase {
    private final TestRenderTemplateVersionUseCase delegate;
    public TransactionalTestRenderTemplateVersionUseCase(TestRenderTemplateVersionUseCase d) {
        this.delegate = Objects.requireNonNull(d);
    }
    @Override @Transactional
    public TestRenderResultView execute(TestRenderTemplateVersionCommand c) { return delegate.execute(c); }
}
