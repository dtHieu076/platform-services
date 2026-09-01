package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.RefreshAuthenticationTokenCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.RefreshAuthenticationTokenUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenParserPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationAccountView;
import com.workflowplatform.core.identityaccess.authentication.application.view.TokenRefreshView;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.DisabledAccountPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.TokenRefreshPolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Use Case Handler điều phối nghiệp vụ Silent Auto-refresh Token và đồng bộ quyền hạn tươi
 * (Authority Sync - UC-UR-13 / US-057 S1, S4 / BR-002).
 */
public final class RefreshAuthenticationTokenHandler implements RefreshAuthenticationTokenUseCase {

    private final AuthenticationTokenParserPort parser;
    private final RevokedTokenRepositoryPort revokedTokens;
    private final AuthenticationAccountRepositoryPort accounts;
    private final AuthenticationAuthorizationPort authorization;
    private final AuthenticationTokenIssuerPort issuer;
    private final AuthenticationAuditPort audit;
    private final AuthenticationClockPort clock;
    private final TokenRefreshPolicy refreshPolicy;
    private final DisabledAccountPolicy disabledPolicy;

    public RefreshAuthenticationTokenHandler(
            AuthenticationTokenParserPort parser,
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationAccountRepositoryPort accounts,
            AuthenticationAuthorizationPort authorization,
            AuthenticationTokenIssuerPort issuer,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            TokenRefreshPolicy refreshPolicy,
            DisabledAccountPolicy disabledPolicy) {
        this.parser = Objects.requireNonNull(parser, "parser");
        this.revokedTokens = Objects.requireNonNull(revokedTokens, "revokedTokens");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.issuer = Objects.requireNonNull(issuer, "issuer");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.refreshPolicy = Objects.requireNonNull(refreshPolicy, "refreshPolicy");
        this.disabledPolicy = Objects.requireNonNull(disabledPolicy, "disabledPolicy");
    }

    @Override
    public TokenRefreshView execute(RefreshAuthenticationTokenCommand command) {
        Objects.requireNonNull(command, "command");

        Instant now = clock.now();
        String rawToken = command.token().trim();

        // 1. Giải mã và kiểm tra cấu trúc JWT
        Optional<AuthenticationTokenParserPort.ParsedToken> parsedOptional = parser.parse(rawToken);
        String tokenHash = parser.hash(rawToken);

        // 2. Đối soát Danh sách Đen (Revocation Blacklist)
        boolean isRevoked = revokedTokens.isRevoked(tokenHash);

        // 3. Thực thi Domain Policy kiểm tra điều kiện Refresh
        Instant expiresAt = parsedOptional.map(AuthenticationTokenParserPort.ParsedToken::expiresAt).orElse(null);
        refreshPolicy.validateRefreshable(parsedOptional.isPresent(), isRevoked, expiresAt, now);

        AuthenticationTokenParserPort.ParsedToken parsed = parsedOptional.get();

        // 4. Đối soát tài khoản người dùng trong CSDL
        AuthenticationAccountView account = accounts.findById(parsed.userId())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND,
                        "Tài khoản người dùng không tồn tại trên hệ thống"));

        // 5. Kiểm tra chốt chặn tài khoản bị vô hiệu hóa hoặc đã xóa mềm (E3)
        disabledPolicy.validateActive(account.deletedAt() != null || "disabled".equalsIgnoreCase(account.status()));

        // 6. Nạp tập Vai trò (Roles) và Team Scope mới nhất từ Database (Authority Sync - US-048, US-049, US-057 S1)
        Set<String> freshRoles = authorization.rolesOf(account.id());
        Set<UUID> freshTeamIds = authorization.teamIdsOf(account.id());

        // 7. Thực hiện Token Rotation: Thu hồi Token cũ vào Blacklist để chống tấn công phát lại (Replay Attack)
        revokedTokens.revoke(
                tokenHash,
                parsed.jti(),
                account.id(),
                parsed.expiresAt(),
                now);

        // 8. Phát hành JWT mới mang Roles và Team Scope cập nhật
        TokenRefreshView view = issuer.issueRefresh(
                account.id(),
                account.email(),
                freshRoles,
                freshTeamIds);

        // 9. Ghi nhận Audit Log auth.token_refresh
        audit.tokenRefreshed(account.id());

        return view;
    }
}