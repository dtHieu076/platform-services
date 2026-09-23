package com.workflowplatform.core.identityaccess.authentication.application.port.in;
import com.workflowplatform.core.identityaccess.authentication.application.command.LogoutAuthenticationSessionCommand; import com.workflowplatform.core.identityaccess.authentication.application.view.LogoutView;
public interface LogoutAuthenticationSessionUseCase { LogoutView execute(LogoutAuthenticationSessionCommand command); }
