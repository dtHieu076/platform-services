package com.workflowplatform.core.identityaccess.authentication.service;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.entity.LoginFailureEntity;
import com.workflowplatform.core.identityaccess.authentication.entity.RefreshTokenSessionEntity;
import com.workflowplatform.core.identityaccess.authentication.entity.RevokedTokenEntity;
import com.workflowplatform.core.identityaccess.authentication.mapper.AuthenticationMapper;
import com.workflowplatform.core.identityaccess.authentication.integration.port.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.GoogleTokenVerifierPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.IdentityAccessPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.JwtPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.OrganizationContextPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.OrganizationContextPort.OrganizationSummary;
import com.workflowplatform.core.identityaccess.authentication.integration.port.PasswordEncoderPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.RefreshTokenGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.repository.LoginFailureRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.RevokedTokenRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.SsoLoginStateRepository;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationProvisioningService;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(noRollbackFor = BusinessException.class)
public class AuthenticationService {

    private static final String GENERIC_AUTHENTICATION_ERROR = "Email hoặc mật khẩu không chính xác";
    private static final String STATUS_ACTIVE = "active";
    private static final String STATUS_DISABLED = "disabled";

    private final IdentityAccessPort identity;
    private final OrganizationContextPort orgContext;
    private final AuthenticationAuditPort audit;
    private final PasswordEncoderPort passwords;
    private final JwtPort jwt;
    private final RefreshTokenGeneratorPort refreshGenerator;
    private final GoogleTokenVerifierPort googleVerifier;
    private final RefreshTokenSessionRepository refreshTokens;
    private final RevokedTokenRepository revokedTokens;
    private final LoginFailureRepository loginFailures;
    private final SsoLoginStateRepository ssoStates;
    private final AuthenticationSessionProperties props;
    private final ClockPort clock;
    private final OrganizationProvisioningService orgProvisioning;
    private final UserRepository userRepository;

    // ============================================================
    // LOCAL LOGIN
    // ============================================================

    public AuthenticationSessionResponse login(
            LocalLoginRequest request, String ipAddress, String userAgent) {

        Instant now = clock.now();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        ensureNotLocked(email, now);

        var accountOpt = identity.findByEmail(email);
        if (accountOpt.isEmpty()) {
            passwords.performDummyMatch(request.password());
            recordFailure(email, ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }

        var account = accountOpt.orElseThrow();

        if (account.deletedAt() != null || isDisabled(account)) {
            passwords.performDummyMatch(request.password());
            recordRejection(email, "ACCOUNT_DISABLED", ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }
        if (account.passwordHash() == null || account.passwordHash().isBlank()) {
            passwords.performDummyMatch(request.password());
            recordRejection(email, "NO_LOCAL_CREDENTIAL", ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }

        if (!passwords.matches(request.password(), account.passwordHash())) {
            recordFailure(email, ipAddress, userAgent, now);
            throwGenericAuthenticationError();
        }

        if (account.emailVerifiedAt() == null) {
            audit.loginRejected(email, "EMAIL_NOT_VERIFIED", ipAddress, userAgent);
            throwGenericAuthenticationError();
        }

        loginFailures.deleteByEmail(email);
        identity.markLogin(account.id(), now);
        audit.loginSucceeded(account.id(), account.email(), ipAddress, userAgent);

        return issueSession(account, ipAddress, userAgent, now, resolveOrganization(account));
    }

    // ============================================================
    // GOOGLE LOGIN
    // ============================================================

    public AuthenticationSessionResponse loginWithGoogle(
            String idToken, String ipAddress, String userAgent) {
        Instant now = clock.now();

        var googleInfo = googleVerifier.verify(idToken);
        if (!googleInfo.emailVerified()) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "GOOGLE_EMAIL_NOT_VERIFIED");
        }

        String email = googleInfo.email().trim().toLowerCase(Locale.ROOT);

        IdentityAccessPort.AccountInfo account;
        var existing = identity.findByEmail(email);

        if (existing.isEmpty()) {
            UserEntity newUser = UserEntity.createSsoUser(
                    email, googleInfo.name() != null ? googleInfo.name() : "Google User");
            newUser = userRepository.save(newUser);
            orgProvisioning.provisionPersonalOrganization(
                    newUser.getId(), email, newUser.getDisplayName());
            account = identity.findById(newUser.getId()).orElseThrow();
        } else {
            account = existing.get();
            if (account.deletedAt() != null || isDisabled(account)) {
                throw BusinessException.of(ErrorCode.ACCESS_DENIED, "ACCOUNT_DISABLED");
            }
            if (account.emailVerifiedAt() == null) {
                identity.markEmailVerified(account.id());
            }
        }

        identity.markLogin(account.id(), now);
        return issueSession(account, ipAddress, userAgent, now, resolveOrganization(account));
    }

    // ============================================================
    // REFRESH
    // ============================================================

    public AuthenticationSessionResponse refresh(
            String rawRefreshToken, String ipAddress, String userAgent) {

        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Refresh token không hợp lệ");
        }

        Instant now = clock.now();
        String hash = refreshGenerator.hash(rawRefreshToken);

        RefreshTokenSessionEntity old = refreshTokens
                .findByTokenHashForUpdate(hash)
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.UNAUTHENTICATED, "Refresh token không hợp lệ"));

        if (old.rotated()) {
            refreshTokens.revokeFamily(old.getFamilyId(), now, "REUSE_DETECTED");
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED,
                    "Phiên đã bị thu hồi do phát hiện token được sử dụng lại");
        }
        if (!old.activeAt(now)) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Phiên đã hết hạn hoặc bị thu hồi");
        }

        var account = identity
                .findById(old.getUserId())
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.UNAUTHENTICATED, "Tài khoản không còn khả dụng"));

        if (account.deletedAt() != null || isDisabled(account)) {
            refreshTokens.revokeFamily(old.getFamilyId(), now, "ACCOUNT_DISABLED");
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Tài khoản không còn khả dụng");
        }

        UUID organizationId = old.getOrganizationId();
        if (organizationId == null) {
            organizationId = orgContext
                    .findFirstActiveOrganizationId(account.id())
                    .orElseThrow(
                            () -> BusinessException.of(
                                    ErrorCode.UNAUTHENTICATED, "NO_ACTIVE_ORGANIZATION"));
        }
        if (!orgContext.isActiveMember(account.id(), organizationId)) {
            refreshTokens.revokeFamily(old.getFamilyId(), now, "ORG_MEMBERSHIP_REVOKED");
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED, "Không còn là thành viên của organization");
        }

        return rotateAndBuildResponse(old, account, organizationId, ipAddress, userAgent, now);
    }

    // ============================================================
    // SWITCH ORGANIZATION
    // ============================================================

    public AuthenticationSessionResponse switchOrganization(
            String rawAccessToken,
            String rawRefreshToken,
            UUID targetOrganizationId,
            String ipAddress,
            String userAgent) {

        Instant now = clock.now();

        UUID userId = jwt.parse(rawAccessToken)
                .map(JwtPort.ParsedToken::userId)
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.UNAUTHENTICATED, "Access token required"));

        if (!orgContext.isActiveMember(userId, targetOrganizationId)) {
            throw BusinessException.of(
                    ErrorCode.ACCESS_DENIED, "USER_NOT_MEMBER_OF_TARGET_ORGANIZATION");
        }

        var account = identity.findById(userId).orElseThrow(() -> BusinessException.of(ErrorCode.UNAUTHENTICATED));

        if (account.deletedAt() != null || isDisabled(account)) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Tài khoản không còn khả dụng");
        }

        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String hash = refreshGenerator.hash(rawRefreshToken);
            refreshTokens
                    .findByTokenHashForUpdate(hash)
                    .ifPresent(old -> refreshTokens.revokeFamily(old.getFamilyId(), now, "SWITCH_ORG"));
        }

        return createNewSession(account, targetOrganizationId, ipAddress, userAgent, now);
    }

    // ============================================================
    // LOGOUT
    // ============================================================

    public LogoutResponse logout(String rawRefreshToken, String accessToken) {
        Instant now = clock.now();
        UUID userId = null;

        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            var opt = refreshTokens.findByTokenHashForUpdate(refreshGenerator.hash(rawRefreshToken));
            if (opt.isPresent()) {
                userId = opt.get().getUserId();
                refreshTokens.revokeFamily(opt.get().getFamilyId(), now, "LOGOUT");
            }
        }

        if (accessToken != null && !accessToken.isBlank()) {
            var opt = jwt.parse(accessToken);
            if (opt.isPresent()) {
                userId = opt.get().userId();
                String hash = jwt.hash(accessToken);
                if (!revokedTokens.existsByTokenHash(hash)) {
                    revokedTokens.save(
                            RevokedTokenEntity.create(
                                    hash, opt.get().jti(), opt.get().userId(), opt.get().expiresAt(), now));
                }
            }
        }

        if (userId != null) {
            audit.logout(userId);
        }

        return new LogoutResponse(true);
    }

    // ============================================================
    // CLEANUP
    // ============================================================

    @Transactional
    public void cleanupExpired() {
        Instant now = clock.now();
        revokedTokens.deleteByExpiryAtBefore(now);
        ssoStates.deleteByExpiresAtBefore(now);
        loginFailures.deleteExpiredLocks(now);
        refreshTokens.deleteExpired(now);
    }

    // ============================================================
    // INTERNAL
    // ============================================================

    private AuthenticationSessionResponse issueSession(
            IdentityAccessPort.AccountInfo account,
            String ipAddress,
            String userAgent,
            Instant now,
            UUID organizationId) {

        UUID familyId = UUID.randomUUID();
        Set<String> roles = identity.rolesOf(account.id());
        Set<UUID> teamIds = identity.teamIdsOf(account.id());

        var access = jwt.issueAccess(account.id(), account.email(), roles, teamIds, familyId, organizationId);

        String rawRefresh = refreshGenerator.generate();
        Instant refreshExpires = now.plus(props.refreshTokenTtl());
        Instant absoluteExpires = now.plus(props.absoluteSessionTtl());

        refreshTokens.save(
                RefreshTokenSessionEntity.create(
                        UUID.randomUUID(),
                        account.id(),
                        organizationId,
                        refreshGenerator.hash(rawRefresh),
                        familyId,
                        null,
                        now,
                        refreshExpires,
                        absoluteExpires,
                        ipAddress,
                        userAgent));

        return buildResponse(access, rawRefresh, refreshExpires, account, roles, teamIds, organizationId);
    }

    private AuthenticationSessionResponse rotateAndBuildResponse(
            RefreshTokenSessionEntity old,
            IdentityAccessPort.AccountInfo account,
            UUID organizationId,
            String ipAddress,
            String userAgent,
            Instant now) {

        String newRaw = refreshGenerator.generate();
        UUID nextId = UUID.randomUUID();
        Instant expires = min(now.plus(props.refreshTokenTtl()), old.getAbsoluteExpiresAt());

        old.rotate(nextId, now);
        refreshTokens.save(old);

        refreshTokens.save(
                RefreshTokenSessionEntity.create(
                        nextId,
                        old.getUserId(),
                        organizationId,
                        refreshGenerator.hash(newRaw),
                        old.getFamilyId(),
                        old.getId(),
                        now,
                        expires,
                        old.getAbsoluteExpiresAt(),
                        ipAddress,
                        userAgent));

        Set<String> roles = identity.rolesOf(old.getUserId());
        Set<UUID> teams = identity.teamIdsOf(old.getUserId());

        var access = jwt.issueAccess(
                old.getUserId(), account.email(), roles, teams, old.getFamilyId(), organizationId);

        audit.tokenRefreshed(old.getUserId());

        return buildResponse(access, newRaw, expires, account, roles, teams, organizationId);
    }

    private AuthenticationSessionResponse createNewSession(
            IdentityAccessPort.AccountInfo account,
            UUID organizationId,
            String ipAddress,
            String userAgent,
            Instant now) {

        UUID familyId = UUID.randomUUID();
        Set<String> roles = identity.rolesOf(account.id());
        Set<UUID> teams = identity.teamIdsOf(account.id());

        var access = jwt.issueAccess(account.id(), account.email(), roles, teams, familyId, organizationId);

        String rawRefresh = refreshGenerator.generate();
        Instant refreshExpires = now.plus(props.refreshTokenTtl());
        Instant absoluteExpires = now.plus(props.absoluteSessionTtl());

        refreshTokens.save(
                RefreshTokenSessionEntity.create(
                        UUID.randomUUID(),
                        account.id(),
                        organizationId,
                        refreshGenerator.hash(rawRefresh),
                        familyId,
                        null,
                        now,
                        refreshExpires,
                        absoluteExpires,
                        ipAddress,
                        userAgent));

        audit.tokenRefreshed(account.id());

        return buildResponse(access, rawRefresh, refreshExpires, account, roles, teams, organizationId);
    }

    private AuthenticationSessionResponse buildResponse(
            JwtPort.IssuedToken access,
            String rawRefresh,
            Instant refreshExpires,
            IdentityAccessPort.AccountInfo account,
            Set<String> roles,
            Set<UUID> teams,
            UUID organizationId) {

        List<OrganizationSummary> orgs = orgContext.listActiveOrganizations(account.id());
        String organizationName = orgs.stream()
                .filter(o -> o.id().equals(organizationId))
                .map(OrganizationSummary::name)
                .findFirst()
                .orElse(null);

        List<AuthenticationSessionResponse.AvailableOrganization> available = orgs.stream()
                .map(
                        o -> new AuthenticationSessionResponse.AvailableOrganization(
                                o.id(), o.name(), o.slug(), o.role()))
                .toList();

        var defaultEnv = orgContext.findDefaultForOrganization(organizationId).orElse(null);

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
                teams,
                account.mustChangePassword(),
                available);
    }

    private UUID resolveOrganization(IdentityAccessPort.AccountInfo account) {
        UUID preferred = account.defaultOrganizationId();
        if (preferred != null && orgContext.isActiveMember(account.id(), preferred)) {
            return preferred;
        }
        return orgContext
                .findFirstActiveOrganizationId(account.id())
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "NO_ACTIVE_ORGANIZATION"));
    }

    private void ensureNotLocked(String email, Instant now) {
        loginFailures
                .findByEmail(email)
                .ifPresent(
                        f -> {
                            if (f.isCurrentlyLocked(now)) {
                                throw BusinessException.of(
                                        ErrorCode.TOO_MANY_REQUESTS,
                                        "Tài khoản tạm thời bị khóa. Vui lòng thử lại sau 15 phút.");
                            }
                        });
    }

    private void recordFailure(String email, String ip, String ua, Instant now) {
        int failures = incrementFailure(email, ip, now);
        if (failures >= LoginFailureEntity.MAX_ATTEMPTS) {
            audit.loginBlocked(email, ip, ua);
        } else {
            audit.loginFailed(email, ip, ua);
        }
    }

    private void recordRejection(String email, String reasonCode, String ip, String ua, Instant now) {
        int failures = incrementFailure(email, ip, now);
        audit.loginRejected(email, reasonCode, ip, ua);
        if (failures >= LoginFailureEntity.MAX_ATTEMPTS) {
            audit.loginBlocked(email, ip, ua);
        }
    }

    private int incrementFailure(String email, String ip, Instant now) {
        LoginFailureEntity entity = loginFailures.findByEmail(email)
                .orElseGet(() -> LoginFailureEntity.create(email, ip));
        int count = entity.recordFailureAttempt(now, ip);
        loginFailures.save(entity);
        return count;
    }

    private static boolean isDisabled(IdentityAccessPort.AccountInfo account) {
        return account.status() != null
                && STATUS_DISABLED.equalsIgnoreCase(account.status().trim());
    }

    private static void throwGenericAuthenticationError() {
        throw BusinessException.of(ErrorCode.UNAUTHENTICATED, GENERIC_AUTHENTICATION_ERROR);
    }

    private static Instant min(Instant a, Instant b) {
        return a.isBefore(b) ? a : b;
    }
}