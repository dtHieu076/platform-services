package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.LogoutUserSessionCommand;
import com.workflowplatform.core.identityaccess.user.application.port.in.LogoutUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.application.view.LogoutView;

public final class LogoutUserSessionHandler implements LogoutUserSessionUseCase { private final UserSessionPort sessions; public LogoutUserSessionHandler(UserSessionPort sessions) { this.sessions=sessions; } public LogoutView execute(LogoutUserSessionCommand command) { sessions.invalidate(command.refreshToken()); return new LogoutView(true); } }
