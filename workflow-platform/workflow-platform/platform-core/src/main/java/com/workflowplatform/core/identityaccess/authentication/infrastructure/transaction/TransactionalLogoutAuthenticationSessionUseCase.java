package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.command.LogoutAuthenticationSessionCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LogoutAuthenticationSessionUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.view.LogoutView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalLogoutAuthenticationSessionUseCase implements LogoutAuthenticationSessionUseCase {
    private final LogoutAuthenticationSessionUseCase d;

    public TransactionalLogoutAuthenticationSessionUseCase(LogoutAuthenticationSessionUseCase d) {
        this.d = d;
    }

    @Transactional
    public LogoutView execute(LogoutAuthenticationSessionCommand c) {
        return d.execute(c);
    }

}
