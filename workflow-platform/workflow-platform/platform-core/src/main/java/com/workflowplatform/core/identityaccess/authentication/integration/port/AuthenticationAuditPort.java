package com.workflowplatform.core.identityaccess.authentication.integration.port;

import java.util.UUID;

public interface AuthenticationAuditPort {

    void loginSucceeded(UUID userId, String email, String ipAddress, String userAgent);

    void loginFailed(String email, String ipAddress, String userAgent);

    void loginBlocked(String email, String ipAddress, String userAgent);

    void loginRejected(String email, String reasonCode, String ipAddress, String userAgent);

    void logout(UUID userId);

    void tokenRefreshed(UUID userId);

    void ssoConfigured(UUID actorId, String provider, String issuerUrl);

    void ssoDisabled(UUID actorId, String reason);

    void ssoConnectionTested(String issuerUrl, boolean success);

    void ssoCallbackCompleted(UUID userId, String email);
}