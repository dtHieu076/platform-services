package com.reportplatform.core.tenant.infrastructure.transaction;

import com.reportplatform.core.tenant.application.command.UpdateTenantStatusCommand;
import com.reportplatform.core.tenant.application.port.in.UpdateTenantStatusUseCase;
import com.reportplatform.core.tenant.application.view.TenantDetailView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateTenantStatusUseCase implements UpdateTenantStatusUseCase {

    private final UpdateTenantStatusUseCase delegate;

    public TransactionalUpdateTenantStatusUseCase(UpdateTenantStatusUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public TenantDetailView execute(UpdateTenantStatusCommand command) {
        return delegate.execute(command);
    }
}
