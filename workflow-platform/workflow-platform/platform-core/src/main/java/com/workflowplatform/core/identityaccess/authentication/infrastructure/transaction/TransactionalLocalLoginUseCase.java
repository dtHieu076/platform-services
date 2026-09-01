package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.LocalLoginUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.command.LocalLoginCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalLocalLoginUseCase implements LocalLoginUseCase { private final LocalLoginUseCase delegate; public TransactionalLocalLoginUseCase(LocalLoginUseCase delegate) { this.delegate=delegate; } @Transactional public AuthenticationView execute(LocalLoginCommand command) { return delegate.execute(command); } }
