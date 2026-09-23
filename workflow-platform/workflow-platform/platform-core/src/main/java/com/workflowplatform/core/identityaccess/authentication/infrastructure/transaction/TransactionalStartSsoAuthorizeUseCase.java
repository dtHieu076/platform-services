package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.StartSsoAuthorizeUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.command.StartSsoAuthorizeCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoAuthorizeRedirectView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalStartSsoAuthorizeUseCase implements StartSsoAuthorizeUseCase {
    private final StartSsoAuthorizeUseCase delegate;

    public TransactionalStartSsoAuthorizeUseCase(StartSsoAuthorizeUseCase delegate) {
        this.delegate = delegate;
    }

    @Transactional
    public SsoAuthorizeRedirectView execute(StartSsoAuthorizeCommand command) {
        return delegate.execute(command);
    }
}
