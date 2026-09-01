package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserProfileView;
import com.workflowplatform.core.identityaccess.user.application.command.UpdateMyProfileCommand;

public interface UpdateMyProfileUseCase {
    UserProfileView execute(UpdateMyProfileCommand command);
}
