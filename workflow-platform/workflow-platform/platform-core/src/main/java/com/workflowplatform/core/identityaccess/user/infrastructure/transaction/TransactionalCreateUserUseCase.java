package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.CreateUserUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.CreateUserCommand;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCreateUserUseCase implements CreateUserUseCase { private final CreateUserUseCase delegate; public TransactionalCreateUserUseCase(CreateUserUseCase delegate) { this.delegate=delegate; } @Transactional public UserDetailView execute(CreateUserCommand command) { return delegate.execute(command); } }
