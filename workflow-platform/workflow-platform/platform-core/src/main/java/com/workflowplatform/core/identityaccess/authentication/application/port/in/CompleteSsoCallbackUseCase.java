package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.CompleteSsoCallbackCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoCallbackView;

public interface CompleteSsoCallbackUseCase {
    SsoCallbackView execute(CompleteSsoCallbackCommand command);
}
