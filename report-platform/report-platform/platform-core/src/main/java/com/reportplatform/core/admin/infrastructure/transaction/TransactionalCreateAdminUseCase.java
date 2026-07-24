package com.reportplatform.core.admin.infrastructure.transaction;

import com.reportplatform.core.admin.application.command.CreateAdminCommand;
import com.reportplatform.core.admin.application.port.in.CreateAdminUseCase;
import com.reportplatform.core.admin.application.view.AdminView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalCreateAdminUseCase implements CreateAdminUseCase {
    private final CreateAdminUseCase delegate;
    public TransactionalCreateAdminUseCase(CreateAdminUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public AdminView execute(CreateAdminCommand c) { return delegate.execute(c); }
}
