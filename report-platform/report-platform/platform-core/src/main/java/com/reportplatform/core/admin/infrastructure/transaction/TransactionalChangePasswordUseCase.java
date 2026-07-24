package com.reportplatform.core.admin.infrastructure.transaction;

import com.reportplatform.core.admin.application.command.ChangePasswordCommand;
import com.reportplatform.core.admin.application.port.in.ChangePasswordUseCase;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalChangePasswordUseCase implements ChangePasswordUseCase {
    private final ChangePasswordUseCase delegate;
    public TransactionalChangePasswordUseCase(ChangePasswordUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public void execute(ChangePasswordCommand c) { delegate.execute(c); }
}
