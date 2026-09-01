package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.UpdateMyProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.UpdateMyProfileCommand;
import com.workflowplatform.core.identityaccess.user.application.view.UserProfileView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateMyProfileUseCase implements UpdateMyProfileUseCase { private final UpdateMyProfileUseCase delegate; public TransactionalUpdateMyProfileUseCase(UpdateMyProfileUseCase delegate) { this.delegate=delegate; } @Transactional public UserProfileView execute(UpdateMyProfileCommand command) { return delegate.execute(command); } }
