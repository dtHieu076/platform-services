package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.UpdateUserProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.UpdateUserProfileCommand;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateUserProfileUseCase implements UpdateUserProfileUseCase { private final UpdateUserProfileUseCase delegate; public TransactionalUpdateUserProfileUseCase(UpdateUserProfileUseCase delegate) { this.delegate=delegate; } @Transactional public UserDetailView execute(UpdateUserProfileCommand command) { return delegate.execute(command); } }
