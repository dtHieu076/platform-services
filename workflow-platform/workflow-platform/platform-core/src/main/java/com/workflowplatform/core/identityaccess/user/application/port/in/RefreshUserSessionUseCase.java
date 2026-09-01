package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.SessionRefreshView;
import com.workflowplatform.core.identityaccess.user.application.command.RefreshUserSessionCommand;

public interface RefreshUserSessionUseCase {
    SessionRefreshView execute(RefreshUserSessionCommand command);
}
