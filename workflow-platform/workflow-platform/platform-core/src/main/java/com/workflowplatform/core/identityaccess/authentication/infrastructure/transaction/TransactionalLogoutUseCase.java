package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.LogoutUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.command.LogoutCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.LogoutView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalLogoutUseCase implements LogoutUseCase { private final LogoutUseCase delegate; public TransactionalLogoutUseCase(LogoutUseCase delegate) { this.delegate=delegate; } @Transactional public LogoutView execute(LogoutCommand command) { return delegate.execute(command); } }
