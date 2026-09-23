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
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationSessionView;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.domain.model.RefreshTokenSession;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.BruteForceProtectionPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.DisabledAccountPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.LocalLoginPolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Xử lý đăng nhập bằng tài khoản nội bộ (Brute-force protection, Anti-enumeration, BCrypt, JWT, Audit).
 */
public final class LocalLoginHandler implements LocalLoginUseCase {

    private static final String ACCOUNT_DISABLED = "ACCOUNT_DISABLED";
    private static final String ACCOUNT_DELETED = "ACCOUNT_DELETED";
    private static final String NO_LOCAL_CREDENTIAL = "NO_LOCAL_CREDENTIAL";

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
    private final RefreshTokenRepositoryPort refreshTokens;
    private final RefreshTokenGeneratorPort refreshTokenGenerator;
    private final AuthenticationSessionProperties sessionProperties;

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
            AuthenticationViewMapper mapper,
            RefreshTokenRepositoryPort refreshTokens,
            RefreshTokenGeneratorPort refreshTokenGenerator,
            AuthenticationSessionProperties sessionProperties) {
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
        this.refreshTokens = Objects.requireNonNull(refreshTokens, "refreshTokens");
        this.refreshTokenGenerator = Objects.requireNonNull(refreshTokenGenerator, "refreshTokenGenerator");
        this.sessionProperties = Objects.requireNonNull(sessionProperties, "sessionProperties");
    }

    @Override
    public AuthenticationSessionView execute(LocalLoginCommand command) {
        Objects.requireNonNull(command, "command");

        Instant now = clock.now();
        String email = command.email();
        String ipAddress = command.ipAddress();
        String userAgent = command.userAgent();

        // 1. Kiểm tra giới hạn khóa brute-force
        bruteForcePolicy.validateNotBlocked(
                failures.currentWindow(email, now),
                now);

        // 2. Tìm tài khoản theo email
        Optional<AuthenticationAccountView> accountOptional = accounts.findByEmail(email);

        if (accountOptional.isEmpty()) {
            // Anti-enumeration: Giả lập mã hóa BCrypt để chống timing attack
            credentials.performDummyMatch(command.password());
            recordCredentialFailure(email, ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }

        AuthenticationAccountView account = accountOptional.orElseThrow();

        // 3. Kiểm tra trạng thái bị loại trừ (Đã xóa, vô hiệu hóa, không có mật khẩu)
        if (account.deletedAt() != null) {
            credentials.performDummyMatch(command.password());
            recordRejectedAccount(email, ACCOUNT_DELETED, ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }

        if (isDisabled(account)) {
            credentials.performDummyMatch(command.password());
            recordRejectedAccount(email, ACCOUNT_DISABLED, ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }

        if (!hasLocalCredential(account)) {
            credentials.performDummyMatch(command.password());
            recordRejectedAccount(email, NO_LOCAL_CREDENTIAL, ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }

        // Bảo toàn policy kiềm tra tài khoản active
        disabledPolicy.validateActive(false);

        // 4. Kiểm tra mật khẩu BCrypt
        boolean passwordMatches = credentials.matches(
                command.password(),
                account.passwordHash());

        if (!passwordMatches) {
            recordCredentialFailure(email, ipAddress, userAgent, now);
            loginPolicy.validateCredentialResult(false);
        }

        // 5. Reset đếm lỗi và cập nhật lịch sử đăng nhập thành công
        failures.clearFailures(email);
        accounts.markLogin(account.id(), now);

        // 6. Đọc quyền và team scope mới nhất
        Set<String> roles = authorization.rolesOf(account.id());
        Set<UUID> teamIds = authorization.teamIdsOf(account.id());

        // 7. Tạo token JWT
        UUID familyId = UUID.randomUUID();
        var access = tokens.issueAccess(account.id(), account.email(), roles, teamIds, familyId);
        String rawRefreshToken = refreshTokenGenerator.generate();
        Instant refreshExpiresAt = now.plus(sessionProperties.refreshTokenTtl());
        Instant absoluteExpiresAt = now.plus(sessionProperties.absoluteSessionTtl());
        refreshTokens.save(new RefreshTokenSession(UUID.randomUUID(), account.id(), refreshTokenGenerator.hash(rawRefreshToken), familyId, null, null, now, refreshExpiresAt, absoluteExpiresAt, null, null, null, ipAddress, userAgent));
        String token = access.token();

        // 8. Ghi log audit thành công
        audit.loginSucceeded(
                account.id(),
                account.email(),
                ipAddress,
                userAgent);

        // 9. Trả về kết quả
        return new AuthenticationSessionView(
                token,
                access.expiresAt(),
                rawRefreshToken,
                refreshExpiresAt,
                account.id(),
                account.email(),
                account.displayName(),
                roles,
                teamIds,
                account.mustChangePassword());
    }

    private void recordCredentialFailure(
            String email,
            String ipAddress,
            String userAgent,
            Instant occurredAt) {
        int currentFailures = failures.recordFailure(email, ipAddress, occurredAt);

        if (bruteForcePolicy.shouldBlock(currentFailures)) {
            audit.loginBlocked(email, ipAddress, userAgent);
            return;
        }

        audit.loginFailed(email, ipAddress, userAgent);
    }

    private void recordRejectedAccount(
            String email,
            String reasonCode,
            String ipAddress,
            String userAgent,
            Instant occurredAt) {
        int currentFailures = failures.recordFailure(email, ipAddress, occurredAt);

        audit.loginRejected(email, reasonCode, ipAddress, userAgent);

        if (bruteForcePolicy.shouldBlock(currentFailures)) {
            audit.loginBlocked(email, ipAddress, userAgent);
        }
    }

    private boolean isDisabled(AuthenticationAccountView account) {
        return account.status() != null
                && "disabled".equalsIgnoreCase(account.status().trim());
    }

    private boolean hasLocalCredential(AuthenticationAccountView account) {
        return account.passwordHash() != null
                && !account.passwordHash().isBlank();
    }

    private void throwGenericAuthenticationError() {
        throw new BusinessException(
                ErrorCode.UNAUTHENTICATED,
                LocalLoginPolicy.GENERIC_AUTHENTICATION_ERROR);
    }
}