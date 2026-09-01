package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.LocalLoginCommand;
import com.workflowplatform.core.identityaccess.authentication.application.mapper.AuthenticationViewMapper;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LocalLoginUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationCredentialPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.LoginFailureRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationAccountView;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationView;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.BruteForceProtectionPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.DisabledAccountPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.LocalLoginPolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Use Case Handler điều phối toàn bộ nghiệp vụ xác thực đăng nhập nội bộ (Local Login - UC-UR-10 / US-053).
 */
public final class LocalLoginHandler implements LocalLoginUseCase {

    private final AuthenticationAccountRepositoryPort accounts;
    private final AuthenticationCredentialPort credentials;
    private final AuthenticationAuthorizationPort authorization;
    private final AuthenticationTokenIssuerPort tokens;
    private final LoginFailureRepositoryPort failures;
    private final AuthenticationAuditPort audit;
    private final AuthenticationClockPort clock;
    private final BruteForceProtectionPolicy bruteForcePolicy;
    private final DisabledAccountPolicy disabledPolicy;
    private final LocalLoginPolicy loginPolicy;
    private final AuthenticationViewMapper mapper;

    public LocalLoginHandler(
            AuthenticationAccountRepositoryPort accounts,
            AuthenticationCredentialPort credentials,
            AuthenticationAuthorizationPort authorization,
            AuthenticationTokenIssuerPort tokens,
            LoginFailureRepositoryPort failures,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            BruteForceProtectionPolicy bruteForcePolicy,
            DisabledAccountPolicy disabledPolicy,
            LocalLoginPolicy loginPolicy,
            AuthenticationViewMapper mapper) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.credentials = Objects.requireNonNull(credentials, "credentials");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.failures = Objects.requireNonNull(failures, "failures");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.bruteForcePolicy = Objects.requireNonNull(bruteForcePolicy, "bruteForcePolicy");
        this.disabledPolicy = Objects.requireNonNull(disabledPolicy, "disabledPolicy");
        this.loginPolicy = Objects.requireNonNull(loginPolicy, "loginPolicy");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public AuthenticationView execute(LocalLoginCommand command) {
        Objects.requireNonNull(command, "command");

        Instant now = clock.now();
        String normalizedEmail = command.email() == null ? "" : command.email().trim().toLowerCase(Locale.ROOT);
        String ipAddress = command.ipAddress() == null ? "unknown" : command.ipAddress();
        String userAgent = command.userAgent() == null ? "unknown" : command.userAgent();

        // 1. Kiểm tra chốt chặn Brute-force (5 lần / 15 phút)
        bruteForcePolicy.validateNotBlocked(failures.currentWindow(normalizedEmail, now), now);

        // 2. Tìm kiếm tài khoản trong CSDL
        Optional<AuthenticationAccountView> accountOptional = accounts.findByEmail(normalizedEmail);

        // 3. Xử lý Anti-enumeration khi Email không tồn tại
        if (accountOptional.isEmpty()) {
            int currentFailures = failures.recordFailure(normalizedEmail, ipAddress, now);
            if (bruteForcePolicy.shouldBlock(currentFailures)) {
                audit.loginBlocked(normalizedEmail, ipAddress, userAgent);
            } else {
                audit.loginFailed(normalizedEmail, ipAddress, userAgent);
            }
            throw new BusinessException(
                    ErrorCode.UNAUTHENTICATED,
                    LocalLoginPolicy.GENERIC_AUTHENTICATION_ERROR);
        }

        AuthenticationAccountView account = accountOptional.get();

        // 4. Kiểm tra trạng thái tài khoản bị vô hiệu hóa hoặc xóa mềm
        disabledPolicy.validateActive(account.deletedAt() != null || "disabled".equalsIgnoreCase(account.status()));

        // 5. Đối soát mật khẩu Bcrypt
        boolean passwordMatches = credentials.matches(command.password(), account.passwordHash());
        if (!passwordMatches) {
            int currentFailures = failures.recordFailure(normalizedEmail, ipAddress, now);
            if (bruteForcePolicy.shouldBlock(currentFailures)) {
                audit.loginBlocked(normalizedEmail, ipAddress, userAgent);
            } else {
                audit.loginFailed(normalizedEmail, ipAddress, userAgent);
            }
            loginPolicy.validateCredentialResult(false);
        }

        // 6. Đăng nhập thành công -> Xóa bộ đếm thất bại & cập nhật last_login_at
        failures.clearFailures(normalizedEmail);
        accounts.markLogin(account.id(), now);

        // 7. Nạp quyền tươi (Roles) và phạm vi dữ liệu (Team Scope IDs) từ DB
        Set<String> roles = authorization.rolesOf(account.id());
        Set<UUID> teamIds = authorization.teamIdsOf(account.id());

        // 8. Phát hành JWT Token chuẩn HS256
        String token = tokens.issue(account.id(), account.email(), roles, teamIds);

        // 9. Ghi nhận Audit Log auth.login_success
        audit.loginSucceeded(account.id(), account.email(), ipAddress, userAgent);

        // 10. Trả về AuthenticationView
        return mapper.toAuthenticationView(account, token, roles, teamIds);
    }
}