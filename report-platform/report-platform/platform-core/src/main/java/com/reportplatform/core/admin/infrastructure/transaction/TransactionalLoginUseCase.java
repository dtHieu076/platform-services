package com.reportplatform.core.admin.infrastructure.transaction;

import com.reportplatform.core.admin.application.command.LoginCommand;
import com.reportplatform.core.admin.application.port.in.LoginUseCase;
import com.reportplatform.core.admin.application.view.LoginResultView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalLoginUseCase implements LoginUseCase {
    private final LoginUseCase delegate;
    public TransactionalLoginUseCase(LoginUseCase d) { this.delegate = Objects.requireNonNull(d); }
    
    @Override 
    @Transactional
    public LoginResultView execute(LoginCommand c) { return delegate.execute(c); }
}
