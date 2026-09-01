package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.application.command.UpdateUserProfileCommand;

public interface UpdateUserProfileUseCase {
    UserDetailView execute(UpdateUserProfileCommand command);
}
