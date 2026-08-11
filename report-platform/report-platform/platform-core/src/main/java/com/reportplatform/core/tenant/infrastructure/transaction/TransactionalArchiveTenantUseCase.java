package com.reportplatform.core.tenant.infrastructure.transaction;

import com.reportplatform.core.tenant.application.command.ArchiveTenantCommand;
import com.reportplatform.core.tenant.application.port.in.ArchiveTenantUseCase;
import com.reportplatform.core.tenant.application.view.TenantDetailView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * §11 — Transaction decorator. Cascade deactivate (S5) + archive nằm CHUNG 1 tx:
 * nếu bất kỳ bước nào lỗi → rollback toàn bộ (nguyên tử).
 */
public class TransactionalArchiveTenantUseCase implements ArchiveTenantUseCase {

    private final ArchiveTenantUseCase delegate;

    public TransactionalArchiveTenantUseCase(ArchiveTenantUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public TenantDetailView execute(ArchiveTenantCommand command) {
        return delegate.execute(command);
    }
}