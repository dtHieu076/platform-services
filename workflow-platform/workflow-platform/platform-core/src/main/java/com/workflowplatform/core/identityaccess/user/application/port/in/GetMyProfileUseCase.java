package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserProfileView;
import com.workflowplatform.core.identityaccess.user.application.command.GetMyProfileCommand;

public interface GetMyProfileUseCase {
    UserProfileView execute(GetMyProfileCommand command);
}
