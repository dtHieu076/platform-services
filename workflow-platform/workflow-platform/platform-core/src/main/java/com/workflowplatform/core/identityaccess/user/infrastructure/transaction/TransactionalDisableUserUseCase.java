package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.DisableUserUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.DisableUserCommand;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDisableUserUseCase implements DisableUserUseCase { private final DisableUserUseCase delegate; public TransactionalDisableUserUseCase(DisableUserUseCase delegate) { this.delegate=delegate; } @Transactional public Void execute(DisableUserCommand command) { return delegate.execute(command); } }
