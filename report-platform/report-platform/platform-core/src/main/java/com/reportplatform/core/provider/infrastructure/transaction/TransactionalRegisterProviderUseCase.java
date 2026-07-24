package com.reportplatform.core.provider.infrastructure.transaction;

import com.reportplatform.core.provider.application.command.RegisterProviderCommand;
import com.reportplatform.core.provider.application.port.in.RegisterProviderUseCase;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRegisterProviderUseCase implements RegisterProviderUseCase {
    private final RegisterProviderUseCase delegate;
    public TransactionalRegisterProviderUseCase(RegisterProviderUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ProviderRegisteredView execute(RegisterProviderCommand c) { return delegate.execute(c); }
}
