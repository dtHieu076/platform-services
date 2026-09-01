package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.authentication.application.command.LogoutCommand;
import com.workflowplatform.core.identityaccess.authentication.application.command.RefreshAuthenticationTokenCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.LogoutView;
import com.workflowplatform.core.identityaccess.authentication.application.view.TokenRefreshView;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.LogoutRequest;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.RefreshAuthenticationTokenRequest;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response.TokenRefreshResponse;

/**
 * Mapper chuyển đổi giữa HTTP Request/Response và Command/View cho TokenController.
 */
public final class TokenRestMapper {

    public RefreshAuthenticationTokenCommand toCommand(RefreshAuthenticationTokenRequest request) {
        return new RefreshAuthenticationTokenCommand(request.token());
    }

    public LogoutCommand toCommand(LogoutRequest request) {
        return new LogoutCommand(request.token());
    }

    public TokenRefreshResponse toResponse(TokenRefreshView view) {
        return new TokenRefreshResponse(view.token(), view.expiresAt());
    }

    public LogoutResponse toResponse(LogoutView view) {
        return new LogoutResponse(view.loggedOut());
    }
}