package com.reportplatform.core.provider.infrastructure.transaction;

import com.reportplatform.core.provider.application.command.RotateProviderApiKeyCommand;
import com.reportplatform.core.provider.application.port.in.RotateProviderApiKeyUseCase;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRotateProviderApiKeyUseCase implements RotateProviderApiKeyUseCase {
    private final RotateProviderApiKeyUseCase delegate;
    public TransactionalRotateProviderApiKeyUseCase(RotateProviderApiKeyUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ProviderRegisteredView execute(RotateProviderApiKeyCommand c) { return delegate.execute(c); }
}
