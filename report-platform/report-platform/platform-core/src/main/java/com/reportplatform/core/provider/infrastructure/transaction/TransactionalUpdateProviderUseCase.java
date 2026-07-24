package com.reportplatform.core.provider.infrastructure.transaction;

import com.reportplatform.core.provider.application.command.UpdateProviderCommand;
import com.reportplatform.core.provider.application.port.in.UpdateProviderUseCase;
import com.reportplatform.core.provider.application.view.ProviderView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateProviderUseCase implements UpdateProviderUseCase {
    private final UpdateProviderUseCase delegate;
    public TransactionalUpdateProviderUseCase(UpdateProviderUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ProviderView execute(UpdateProviderCommand c) { return delegate.execute(c); }
}
