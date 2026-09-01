package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.RefreshAuthenticationTokenCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.TokenRefreshView;

public interface RefreshAuthenticationTokenUseCase {
    TokenRefreshView execute(RefreshAuthenticationTokenCommand command);
}
