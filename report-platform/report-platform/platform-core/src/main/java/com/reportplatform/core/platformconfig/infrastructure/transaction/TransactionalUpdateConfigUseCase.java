package com.reportplatform.core.platformconfig.infrastructure.transaction;

import com.reportplatform.core.platformconfig.application.command.UpdateConfigCommand;
import com.reportplatform.core.platformconfig.application.port.in.UpdateConfigUseCase;
import com.reportplatform.core.platformconfig.application.view.ConfigView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateConfigUseCase implements UpdateConfigUseCase {
    private final UpdateConfigUseCase delegate;
    public TransactionalUpdateConfigUseCase(UpdateConfigUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ConfigView execute(UpdateConfigCommand c) { return delegate.execute(c); }
}
