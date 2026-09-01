package com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.user.application.command.*;
import com.workflowplatform.core.identityaccess.user.application.view.*;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.RefreshUserSessionRequest;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.response.*;

public final class UserSessionRestMapper { public RefreshUserSessionCommand toCommand(RefreshUserSessionRequest r) { return new RefreshUserSessionCommand(r.refreshToken()); } public LogoutUserSessionCommand toLogoutCommand(RefreshUserSessionRequest r) { return new LogoutUserSessionCommand(r.refreshToken()); } public SessionRefreshResponse toResponse(SessionRefreshView v) { return new SessionRefreshResponse(v.accessToken(),v.refreshToken(),v.expiresAt()); } public LogoutResponse toResponse(LogoutView v) { return new LogoutResponse(v.loggedOut()); } }
