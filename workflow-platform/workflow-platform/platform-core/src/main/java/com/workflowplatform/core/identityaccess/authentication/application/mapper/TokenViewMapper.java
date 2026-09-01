package com.workflowplatform.core.identityaccess.authentication.application.mapper;

import com.workflowplatform.core.identityaccess.authentication.application.view.LogoutView;
import com.workflowplatform.core.identityaccess.authentication.application.view.TokenRefreshView;
import java.time.Instant;

/**
 * Mapper chuyển đổi dữ liệu Token sang các Application Views tương ứng.
 */
public final class TokenViewMapper {

    public TokenRefreshView toRefreshView(String token, Instant expiresAt) {
        return new TokenRefreshView(token, expiresAt);
    }

    public LogoutView toLogoutView(boolean success) {
        return new LogoutView(success);
    }
}