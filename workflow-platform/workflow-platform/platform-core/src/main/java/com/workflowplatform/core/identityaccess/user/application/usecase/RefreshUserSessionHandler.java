package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.RefreshUserSessionCommand;
import com.workflowplatform.core.identityaccess.user.application.port.in.RefreshUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.application.view.SessionRefreshView;

public final class RefreshUserSessionHandler implements RefreshUserSessionUseCase { private final UserSessionPort sessions; public RefreshUserSessionHandler(UserSessionPort sessions) { this.sessions=sessions; } public SessionRefreshView execute(RefreshUserSessionCommand command) { return sessions.refresh(command.refreshToken()); } }
