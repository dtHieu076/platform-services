package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.LogoutUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.LogoutUserSessionCommand;
import com.workflowplatform.core.identityaccess.user.application.view.LogoutView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalLogoutUserSessionUseCase implements LogoutUserSessionUseCase { private final LogoutUserSessionUseCase delegate; public TransactionalLogoutUserSessionUseCase(LogoutUserSessionUseCase delegate) { this.delegate=delegate; } @Transactional public LogoutView execute(LogoutUserSessionCommand command) { return delegate.execute(command); } }
