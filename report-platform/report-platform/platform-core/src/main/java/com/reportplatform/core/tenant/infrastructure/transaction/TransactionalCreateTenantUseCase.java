package com.reportplatform.core.tenant.infrastructure.transaction;

import com.reportplatform.core.tenant.application.command.CreateTenantCommand;
import com.reportplatform.core.tenant.application.port.in.CreateTenantUseCase;
import com.reportplatform.core.tenant.application.view.TenantDetailView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * §11 — Transaction là detail. Wrap use case POJO.
 * Chỉ đây được phép có @Transactional.
 */
public class TransactionalCreateTenantUseCase implements CreateTenantUseCase {

    private final CreateTenantUseCase delegate;

    public TransactionalCreateTenantUseCase(CreateTenantUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public TenantDetailView execute(CreateTenantCommand command) {
        return delegate.execute(command);
    }
}
