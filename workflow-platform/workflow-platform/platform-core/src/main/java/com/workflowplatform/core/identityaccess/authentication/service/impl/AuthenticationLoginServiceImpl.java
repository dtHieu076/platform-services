package com.workflowplatform.core.identityaccess.authentication.service.impl;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.dto.request.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.entity.LoginFailureEntity;
import com.workflowplatform.core.identityaccess.authentication.entity.RefreshTokenSessionEntity;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAccountPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationEnvironmentPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationOrganizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.GoogleTokenVerifierPort;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.integration.PasswordEncoderPort;
import com.workflowplatform.core.identityaccess.authentication.integration.RefreshTokenGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.mapper.AuthenticationMapper;
import com.workflowplatform.core.identityaccess.authentication.policy.BruteForceProtectionPolicy;
import com.workflowplatform.core.identityaccess.authentication.policy.LocalLoginPolicy;
import com.workflowplatform.core.identityaccess.authentication.repository.LoginFailureRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationLoginService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationProvisioningService;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(noRollbackFor = BusinessException.class)
public class AuthenticationLoginServiceImpl implements AuthenticationLoginService {

    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final Duration WINDOW_DURATION = Duration.ofMinutes(15);

    private final AuthenticationAccountPort accounts;
    private final AuthenticationAuthorizationPort authorization;
    private final AuthenticationOrganizationPort organizations;
    private final AuthenticationEnvironmentPort environments;
    private final AuthenticationAuditPort audit;
    private final PasswordEncoderPort passwords;
    private final JwtIssuerPort jwtIssuer;
    private final RefreshTokenGeneratorPort refreshGenerator;
    private final RefreshTokenSessionRepository refreshTokens;
    private final LoginFailureRepository loginFailures;
    private final AuthenticationSessionProperties sessionProperties;
    private final BruteForceProtectionPolicy bruteForcePolicy;
    private final LocalLoginPolicy loginPolicy;
    private final ClockPort clock;
    private final GoogleTokenVerifierPort googleVerifier;
    private final OrganizationProvisioningService orgProvisioning;
    private final UserRepository userRepository;

    @Override
    public AuthenticationSessionResponse login(
            LocalLoginRequest request, String ipAddress, String userAgent) {

        Instant now = clock.now();
        String email = request.email().trim().toLowerCase();

        checkNotLocked(email, now);

        var accountOpt = accounts.findByEmail(email);
        if (accountOpt.isEmpty()) {
            passwords.performDummyMatch(request.password());
            recordFailure(email, ipAddress, userAgent, now);
            throwGeneric();
        }

        var account = accountOpt.orElseThrow();

        if (account.deletedAt() != null || isDisabled(account)) {
            passwords.performDummyMatch(request.password());
            recordRejection(email, "ACCOUNT_DISABLED", ipAddress, userAgent, now);
            throwGeneric();
        }
        if (account.passwordHash() == null || account.passwordHash().isBlank()) {
            passwords.performDummyMatch(request.password());
            recordRejection(email, "NO_LOCAL_CREDENTIAL", ipAddress, userAgent, now);
            throwGeneric();
        }

        if (!passwords.matches(request.password(), account.passwordHash())) {
            recordFailure(email, ipAddress, userAgent, now);
            loginPolicy.validateCredentialResult(false);
        }

        if (account.emailVerifiedAt() == null) {
            audit.loginRejected(email, "EMAIL_NOT_VERIFIED", ipAddress, userAgent);
            throwGeneric();
        }

        UUID organizationId = resolveOrganization(account);
        String organizationName = resolveOrganizationName(account.id(), organizationId);
        var defaultEnv = environments.findDefaultForOrganization(organizationId).orElse(null);

        loginFailures.deleteByEmail(email);
        accounts.markLogin(account.id(), now);

        Set<String> roles = authorization.rolesOf(account.id());
        Set<UUID> teamIds = authorization.teamIdsOf(account.id());

        UUID familyId = UUID.randomUUID();
        var access = jwtIssuer.issueAccess(
                account.id(), account.email(), roles, teamIds, familyId, organizationId);

        String rawRefresh = refreshGenerator.generate();
        String tokenHash = refreshGenerator.hash(rawRefresh);
        Instant refreshExpires = now.plus(sessionProperties.refreshTokenTtl());
        Instant absoluteExpires = now.plus(sessionProperties.absoluteSessionTtl());

        refreshTokens.save(
                        RefreshTokenSessionEntity.create(
                        UUID.randomUUID(),
                        account.id(),
                        organizationId,
                                tokenHash,
                        familyId,
                        null,
                        now,
                        refreshExpires,
                        absoluteExpires,
                        ipAddress,
                        userAgent));

        audit.loginSucceeded(account.id(), account.email(), ipAddress, userAgent);

        List<AuthenticationSessionResponse.AvailableOrganization> availableOrganizations = organizations
                .listActiveOrganizations(account.id()).stream()
                .map(
                        o -> new AuthenticationSessionResponse.AvailableOrganization(
                                o.id(), o.name(), o.slug(), o.role()))
                .toList();

        return AuthenticationMapper.toSessionResponse(
                        access.token(),
                access.expiresAt(),
                rawRefresh,
                        refreshExpires,
                account.id(),
                account.email(),
                account.displayName(),
                organizationId,
                        organizationName,
                defaultEnv == null ? null : defaultEnv.id(),
                defaultEnv == null ? null : defaultEnv.name(),
                roles,
                        teamIds,
                account.mustChangePassword(),
                availableOrganizations);
    }

    @Override
    public AuthenticationSessionResponse loginWithGoogle(String idToken, String ipAddress, String userAgent) {
        Instant now = clock.now();

        // 1. Verify token
        var googleInfo = googleVerifier.verify(idToken);
        if (!googleInfo.emailVerified()) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "GOOGLE_EMAIL_NOT_VERIFIED");
        }

        String email = googleInfo.email().trim().toLowerCase();

        // 2. Tìm account hoặc tạo mới
        var accountOpt = accounts.findByEmail(email);
        AuthenticationAccountPort.AccountInfo account;

        if (accountOpt.isEmpty()) {
            // Tạo user mới từ Google
            UserEntity newUser = UserEntity.createSsoUser(email,
                    googleInfo.name() != null ? googleInfo.name() : "Google User");
            newUser = userRepository.save(newUser);

            // Auto provision workspace + default environment cho user mới
            orgProvisioning.provisionPersonalOrganization(newUser.getId(), email, newUser.getDisplayName());

            // Lấy lại thông tin account sau khi tạo
            account = accounts.findById(newUser.getId()).orElseThrow();
        } else {
            account = accountOpt.get();
            if (account.deletedAt() != null || isDisabled(account)) {
                throw BusinessException.of(ErrorCode.ACCESS_DENIED, "ACCOUNT_DISABLED");
            }
            // Nếu trước đó tạo bằng form chưa verify, giờ Google verify rồi thì cập nhật
            if (account.emailVerifiedAt() == null) {
                // Cần gọi port hoặc repo để mark verified
                accounts.markEmailVerified(account.id());
            }
        }

        // 3. Cấp phát session
        return issueSessionForUser(account, ipAddress, userAgent, now);
    }

    private AuthenticationSessionResponse issueSessionForUser(
            AuthenticationAccountPort.AccountInfo account, String ipAddress, String userAgent, Instant now) {

        UUID organizationId = resolveOrganization(account);
        String organizationName = resolveOrganizationName(account.id(), organizationId);
        var defaultEnv = environments.findDefaultForOrganization(organizationId).orElse(null);

        accounts.markLogin(account.id(), now);

        Set<String> roles = authorization.rolesOf(account.id());
        Set<UUID> teamIds = authorization.teamIdsOf(account.id());

        UUID familyId = UUID.randomUUID();
        var access = jwtIssuer.issueAccess(account.id(), account.email(), roles, teamIds, familyId, organizationId);

        String rawRefresh = refreshGenerator.generate();
        String tokenHash = refreshGenerator.hash(rawRefresh);
        Instant refreshExpires = now.plus(sessionProperties.refreshTokenTtl());
        Instant absoluteExpires = now.plus(sessionProperties.absoluteSessionTtl());

        refreshTokens.save(
                RefreshTokenSessionEntity.create(
                        UUID.randomUUID(), account.id(), organizationId, tokenHash,
                        familyId, null, now, refreshExpires, absoluteExpires, ipAddress, userAgent));

        List<AuthenticationSessionResponse.AvailableOrganization> availableOrganizations = organizations
                .listActiveOrganizations(account.id()).stream()
                .map(o -> new AuthenticationSessionResponse.AvailableOrganization(o.id(), o.name(), o.slug(), o.role()))
                .toList();

        return AuthenticationMapper.toSessionResponse(
                access.token(), access.expiresAt(), rawRefresh, refreshExpires,
                account.id(), account.email(), account.displayName(),
                organizationId, organizationName,
                defaultEnv == null ? null : defaultEnv.id(),
                defaultEnv == null ? null : defaultEnv.name(),
                roles, teamIds, account.mustChangePassword(), availableOrganizations);
    }

    private UUID resolveOrganization(AuthenticationAccountPort.AccountInfo account) {
        UUID preferred = account.defaultOrganizationId();
        if (preferred != null && organizations.isActiveMember(account.id(), preferred)) {
            return preferred;
        }
        return organizations
                .findFirstActiveOrganizationId(account.id())
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.VALIDATION_ERROR, "NO_ACTIVE_ORGANIZATION"));
    }

    private String resolveOrganizationName(UUID userId, UUID organizationId) {
        return organizations.listActiveOrganizations(userId).stream()
                .filter(o -> o.id().equals(organizationId))
                .map(AuthenticationOrganizationPort.OrganizationSummary::name)
                .findFirst()
                .orElse(null);
    }

    private void checkNotLocked(String email, Instant now) {
        loginFailures
                .findByEmail(email)
                .ifPresent(
                        f -> {
                            if (f.getLockedUntil() != null && f.getLockedUntil().isAfter(now)) {
                                throw BusinessException.of(
                                        ErrorCode.TOO_MANY_REQUESTS,
                                        "Tài khoản tạm thời bị khóa. Vui lòng thử lại sau 15 phút.");
                            }
                        });
    }

    private void recordFailure(String email, String ip, String ua, Instant now) {
        int failures = incrementFailure(email, ip, now);
        if (bruteForcePolicy.shouldBlock(failures)) {
            audit.loginBlocked(email, ip, ua);
        } else {
            audit.loginFailed(email, ip, ua);
        }
    }

    private void recordRejection(
            String email, String reasonCode, String ip, String ua, Instant now) {
        int failures = incrementFailure(email, ip, now);
        audit.loginRejected(email, reasonCode, ip, ua);
        if (bruteForcePolicy.shouldBlock(failures)) {
            audit.loginBlocked(email, ip, ua);
        }
    }

    private int incrementFailure(String email, String ip, Instant now) {
        LoginFailureEntity entity = loginFailures
                .findByEmail(email)
                .orElseGet(() -> LoginFailureEntity.create(email, ip, now));

        if (entity.getFirstFailureAt() == null
                || Duration.between(entity.getFirstFailureAt(), now).compareTo(WINDOW_DURATION) > 0) {
            entity.setFailedAttempts(1);
            entity.setFirstFailureAt(now);
            entity.setLockedUntil(null);
        } else {
            int next = entity.getFailedAttempts() + 1;
            entity.setFailedAttempts(next);
            if (next >= 5) {
                entity.setLockedUntil(now.plus(LOCK_DURATION));
            }
        }
        entity.setIpAddress(ip);
        loginFailures.save(entity);
        return entity.getFailedAttempts();
    }

    private boolean isDisabled(AuthenticationAccountPort.AccountInfo account) {
        return account.status() != null && "disabled".equalsIgnoreCase(account.status().trim());
    }

    private void throwGeneric() {
        throw new BusinessException(
                ErrorCode.UNAUTHENTICATED, LocalLoginPolicy.GENERIC_AUTHENTICATION_ERROR);
    }
}