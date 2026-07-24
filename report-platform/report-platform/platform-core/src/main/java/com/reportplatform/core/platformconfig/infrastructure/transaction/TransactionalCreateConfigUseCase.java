package com.reportplatform.core.platformconfig.infrastructure.transaction;

import com.reportplatform.core.platformconfig.application.command.CreateConfigCommand;
import com.reportplatform.core.platformconfig.application.port.in.CreateConfigUseCase;
import com.reportplatform.core.platformconfig.application.view.ConfigView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalCreateConfigUseCase implements CreateConfigUseCase {
    private final CreateConfigUseCase delegate;
    public TransactionalCreateConfigUseCase(CreateConfigUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ConfigView execute(CreateConfigCommand c) { return delegate.execute(c); }
}
