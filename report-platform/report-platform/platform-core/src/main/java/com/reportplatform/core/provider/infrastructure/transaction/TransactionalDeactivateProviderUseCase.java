package com.reportplatform.core.provider.infrastructure.transaction;

import com.reportplatform.core.provider.application.command.DeactivateProviderCommand;
import com.reportplatform.core.provider.application.port.in.DeactivateProviderUseCase;
import com.reportplatform.core.provider.application.view.ProviderView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalDeactivateProviderUseCase implements DeactivateProviderUseCase {
    private final DeactivateProviderUseCase delegate;
    public TransactionalDeactivateProviderUseCase(DeactivateProviderUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ProviderView execute(DeactivateProviderCommand c) { return delegate.execute(c); }
}
