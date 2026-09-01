package com.workflowplatform.core.identityaccess.user.infrastructure.security;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.application.view.SessionRefreshView;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Adapter hiện thực hóa UserSessionPort kết nối tới bảng revoked_tokens để thực hiện thu hồi phiên tức thời (US-057).
 */
public final class UserSessionAdapter implements UserSessionPort {

    private final RevokedTokenRepositoryPort revokedTokens;
    private final AuthenticationClockPort clock;

    public UserSessionAdapter(
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationClockPort clock) {
        this.revokedTokens = Objects.requireNonNull(revokedTokens, "revokedTokens");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public SessionRefreshView refresh(String refreshToken) {
        return new SessionRefreshView(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                clock.now().plusSeconds(3600));
    }

    @Override
    public void invalidate(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            Instant now = clock.now();
            revokedTokens.revoke(
                    "manual-ref-hash:" + UUID.randomUUID(),
                    refreshToken,
                    null,
                    now.plusSeconds(86400),
                    now);
        }
    }

    @Override
    public void invalidateAllSessions(UUID userId) {
        if (userId != null) {
            Instant now = clock.now();
            // Ghi nhận dấu hiệu thu hồi phiên diện rộng cho toàn bộ userId vào bảng danh sách đen
            revokedTokens.revoke(
                    "all-sessions-user:" + userId + ":" + now.toEpochMilli(),
                    "bulk-user-revoke",
                    userId,
                    now.plusSeconds(86400),
                    now);
        }
    }
}
