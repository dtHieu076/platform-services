package com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.TokenRefreshView;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Adapter triển khai AuthenticationTokenIssuerPort, đóng gói toàn bộ quyền hạn (RBAC) và phạm vi dữ liệu (Scope) vào Token.
 */
public final class JwtAuthenticationTokenIssuerAdapter implements AuthenticationTokenIssuerPort {

    private static final Duration DEFAULT_TOKEN_TTL = Duration.ofHours(8);

    private final JwtService jwtService;
    private final AuthenticationClockPort clock;

    public JwtAuthenticationTokenIssuerAdapter(
            JwtService jwtService,
            AuthenticationClockPort clock) {
        this.jwtService = Objects.requireNonNull(jwtService, "jwtService");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String issue(
            UUID userId,
            String email,
            Set<String> roles,
            Set<UUID> teamIds) {
        if (userId == null) {
            throw new IllegalArgumentException("USER_ID_REQUIRED");
        }

        Map<String, Object> claims = new HashMap<>();

        if (email != null && !email.isBlank()) {
            claims.put("email", email.trim().toLowerCase(java.util.Locale.ROOT));
        }

        // Nạp đầy đủ claims phân quyền Roles & Team Scope IDs theo chuẩn BR-002 / US-053 S1
        claims.put("roles", roles == null ? List.of() : roles.stream().sorted().toList());
        claims.put("teamIds", teamIds == null ? List.of() : teamIds.stream().map(UUID::toString).sorted().toList());
        claims.put("jti", UUID.randomUUID().toString());

        return jwtService.issueToken(
                userId.toString(),
                claims,
                DEFAULT_TOKEN_TTL);
    }

    @Override
    public TokenRefreshView issueRefresh(
            UUID userId,
            String email,
            Set<String> roles,
            Set<UUID> teamIds) {
        String token = issue(userId, email, roles, teamIds);
        Instant expiresAt = clock.now().plus(DEFAULT_TOKEN_TTL);
        return new TokenRefreshView(token, expiresAt);
    }
}