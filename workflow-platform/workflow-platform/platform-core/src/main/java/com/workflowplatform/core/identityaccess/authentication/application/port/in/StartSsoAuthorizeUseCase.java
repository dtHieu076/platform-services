package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.StartSsoAuthorizeCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoAuthorizeRedirectView;

public interface StartSsoAuthorizeUseCase {
    SsoAuthorizeRedirectView execute(StartSsoAuthorizeCommand command);
}
