package com.reportplatform.core.reportdefinition.infrastructure.transaction;

import com.reportplatform.core.reportdefinition.application.command.PublishVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.PublishVersionUseCase;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalPublishVersionUseCase implements PublishVersionUseCase {
    private final PublishVersionUseCase delegate;
    public TransactionalPublishVersionUseCase(PublishVersionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public VersionView execute(PublishVersionCommand c) { return delegate.execute(c); }
}
