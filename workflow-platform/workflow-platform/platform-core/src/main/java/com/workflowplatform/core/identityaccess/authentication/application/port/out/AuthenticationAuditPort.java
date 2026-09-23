package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import java.util.UUID;

/**
 * Port ghi nhận các sự kiện Audit của bounded context Authentication.
 */
public interface AuthenticationAuditPort {

    void loginSucceeded(
            UUID userId,
            String email,
            String ipAddress,
            String userAgent);

    void loginFailed(
            String email,
            String ipAddress,
            String userAgent);

    void loginBlocked(
            String email,
            String ipAddress,
            String userAgent);

    /**
     * Ghi nguyên nhân nội bộ khi tài khoản bị từ chối đăng nhập.
     *
     * <p>Reason code chỉ được lưu trong Audit nội bộ. HTTP response
     * vẫn sử dụng thông báo xác thực chung để chống dò quét tài khoản.</p>
     */
    void loginRejected(
            String email,
            String reasonCode,
            String ipAddress,
            String userAgent);

    void logout(UUID userId);

    void tokenRefreshed(UUID userId);

    void ssoConfigured(
            UUID actorId,
            String provider,
            String issuerUrl);

    void ssoDisabled(
            UUID actorId,
            String reason);

    void ssoConnectionTested(
            String issuerUrl,
            boolean success);

    void ssoCallbackCompleted(
            UUID userId,
            String email);
}