package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.command.RefreshAuthenticationSessionCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.RefreshAuthenticationSessionUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationSessionView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalRefreshAuthenticationSessionUseCase implements RefreshAuthenticationSessionUseCase {
    private final RefreshAuthenticationSessionUseCase d;

    public TransactionalRefreshAuthenticationSessionUseCase(RefreshAuthenticationSessionUseCase d) {
        this.d = d;
    }

    @Transactional
    public AuthenticationSessionView execute(RefreshAuthenticationSessionCommand c) {
        return d.execute(c);
    }
}
