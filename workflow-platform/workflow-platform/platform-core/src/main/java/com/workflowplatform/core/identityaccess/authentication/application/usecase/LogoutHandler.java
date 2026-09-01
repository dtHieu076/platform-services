package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.LogoutCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LogoutUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenParserPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.LogoutView;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.LogoutPolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Use Case Handler điều phối nghiệp vụ Đăng xuất chủ động và thu hồi Token (Active Logout - UC-UR-13 / US-057 S2).
 */
public final class LogoutHandler implements LogoutUseCase {

    private final AuthenticationTokenParserPort parser;
    private final RevokedTokenRepositoryPort revokedTokens;
    private final AuthenticationAuditPort audit;
    private final AuthenticationClockPort clock;
    private final LogoutPolicy logoutPolicy;

    public LogoutHandler(
            AuthenticationTokenParserPort parser,
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            LogoutPolicy logoutPolicy) {
        this.parser = Objects.requireNonNull(parser, "parser");
        this.revokedTokens = Objects.requireNonNull(revokedTokens, "revokedTokens");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.logoutPolicy = Objects.requireNonNull(logoutPolicy, "logoutPolicy");
    }

    @Override
    public LogoutView execute(LogoutCommand command) {
        Objects.requireNonNull(command, "command");

        // 1. Kiểm tra tính hợp lệ của lệnh logout
        logoutPolicy.validateLogoutToken(command.token());

        Instant now = clock.now();
        String rawToken = command.token().trim();

        // 2. Phân tích token để lấy metadata (jti, userId, expiresAt)
        Optional<AuthenticationTokenParserPort.ParsedToken> parsedOptional = parser.parse(rawToken);
        if (parsedOptional.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.UNAUTHENTICATED,
                    "Token đăng xuất không hợp lệ hoặc sai định dạng chữ ký");
        }

        AuthenticationTokenParserPort.ParsedToken parsed = parsedOptional.get();
        String tokenHash = parser.hash(rawToken);

        // 3. Đưa Token vào danh sách đen CSDL nếu chưa bị thu hồi
        if (!revokedTokens.isRevoked(tokenHash)) {
            revokedTokens.revoke(
                    tokenHash,
                    parsed.jti(),
                    parsed.userId(),
                    parsed.expiresAt(),
                    now);
        }

        // 4. Ghi nhận Audit Log auth.logout
        audit.logout(parsed.userId());

        return new LogoutView(true);
    }
}