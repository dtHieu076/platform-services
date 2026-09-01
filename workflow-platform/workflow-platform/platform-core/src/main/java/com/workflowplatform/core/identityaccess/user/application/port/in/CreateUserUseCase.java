package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.application.command.CreateUserCommand;

public interface CreateUserUseCase {
    UserDetailView execute(CreateUserCommand command);
}
