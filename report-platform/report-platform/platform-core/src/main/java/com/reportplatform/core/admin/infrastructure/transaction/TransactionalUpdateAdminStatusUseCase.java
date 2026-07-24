package com.reportplatform.core.admin.infrastructure.transaction;

import com.reportplatform.core.admin.application.command.UpdateAdminStatusCommand;
import com.reportplatform.core.admin.application.port.in.UpdateAdminStatusUseCase;
import com.reportplatform.core.admin.application.view.AdminView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateAdminStatusUseCase implements UpdateAdminStatusUseCase {
    private final UpdateAdminStatusUseCase delegate;
    public TransactionalUpdateAdminStatusUseCase(UpdateAdminStatusUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public AdminView execute(UpdateAdminStatusCommand c) { return delegate.execute(c); }
}
