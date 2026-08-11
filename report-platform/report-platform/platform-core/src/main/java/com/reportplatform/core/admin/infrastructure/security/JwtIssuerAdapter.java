package com.reportplatform.core.admin.infrastructure.security;

import com.reportplatform.core.admin.application.port.out.JwtIssuer;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.platform.security.crypto.JwtTokenProvider;
import com.reportplatform.core.shared.domain.vo.TenantId;
import java.time.Instant;
import java.util.Objects;

/**
 * Adapter dùng {@link JwtTokenProvider} từ tầng platform.
 * Không sờ trực tiếp thư viện JWT.
 */
public final class JwtIssuerAdapter implements JwtIssuer {
    private final JwtTokenProvider provider;
    public JwtIssuerAdapter(JwtTokenProvider provider) {
        this.provider = Objects.requireNonNull(provider);
    }
    @Override
    public IssuedToken issue(AdminId id, Username username, AdminRole role, TenantId tenantId) {
        JwtTokenProvider.Token t = provider.issueAdminToken(
                id.value(), username.value(), role.name(),
                tenantId == null ? null : tenantId.value());
        return new IssuedToken(t.value(), t.expiresAt());
    }
    /**
     * NOTE: {@link JwtTokenProvider} phải expose 1 method:
     * <pre>Token issueAdminToken(UUID id, String username, String role, UUID tenantId)</pre>
     * trả về {@code record Token(String value, Instant expiresAt)}.
     * Nếu implementation cũ khác, adapt lại tại đây — KHÔNG sửa application/domain.
     */
    @SuppressWarnings("unused")
    private static void refInstant() { Instant _ignored = Instant.now(); }
}
