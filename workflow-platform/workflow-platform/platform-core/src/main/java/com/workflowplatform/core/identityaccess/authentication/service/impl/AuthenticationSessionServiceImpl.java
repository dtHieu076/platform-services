package com.workflowplatform.core.identityaccess.authentication.service.impl;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.entity.RefreshTokenSessionEntity;
import com.workflowplatform.core.identityaccess.authentication.entity.RevokedTokenEntity;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAccountPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationEnvironmentPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationOrganizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtParserPort;
import com.workflowplatform.core.identityaccess.authentication.integration.RefreshTokenGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.mapper.AuthenticationMapper;
import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.RevokedTokenRepository;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationSessionService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthenticationSessionServiceImpl implements AuthenticationSessionService {

    private final RefreshTokenSessionRepository refreshTokens;
    private final RevokedTokenRepository revokedTokens;
    private final RefreshTokenGeneratorPort refreshGenerator;
    private final JwtIssuerPort jwtIssuer;
    private final JwtParserPort jwtParser;
    private final AuthenticationAccountPort accounts;
    private final AuthenticationAuthorizationPort authorization;
    private final AuthenticationOrganizationPort organizations;
    private final AuthenticationEnvironmentPort environments;
    private final AuthenticationAuditPort audit;
    private final AuthenticationSessionProperties props;
    private final ClockPort clock;

    @Override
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
                        () -> BusinessException.of(
                                ErrorCode.UNAUTHENTICATED, "Refresh token không hợp lệ"));

        if (old.rotated()) {
            refreshTokens.revokeFamily(old.getFamilyId(), now, "REUSE_DETECTED");
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED,
                    "Phiên đã bị thu hồi do phát hiện token được sử dụng lại");
        }
        if (!old.activeAt(now)) {
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED, "Phiên đã hết hạn hoặc bị thu hồi");
        }

        var account = accounts
                .findById(old.getUserId())
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.UNAUTHENTICATED, "Tài khoản không còn khả dụng"));

        if (account.deletedAt() != null || isDisabled(account)) {
            refreshTokens.revokeFamily(old.getFamilyId(), now, "ACCOUNT_DISABLED");
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED, "Tài khoản không còn khả dụng");
        }

        UUID organizationId = old.getOrganizationId();
        if (organizationId == null) {
            organizationId = resolveFallbackOrganization(account);
        }
        if (!organizations.isActiveMember(account.id(), organizationId)) {
            refreshTokens.revokeFamily(old.getFamilyId(), now, "ORG_MEMBERSHIP_REVOKED");
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED, "Không còn là thành viên của organization");
        }

        return rotateAndBuildResponse(old, account, organizationId, ipAddress, userAgent, now);
    }

    @Override
    public AuthenticationSessionResponse switchOrganization(
            UUID userId,
            String rawRefreshToken,
            UUID targetOrganizationId,
            String ipAddress,
            String userAgent) {

        Instant now = clock.now();

        if (!organizations.isActiveMember(userId, targetOrganizationId)) {
            throw BusinessException.of(
                    ErrorCode.ACCESS_DENIED, "USER_NOT_MEMBER_OF_TARGET_ORGANIZATION");
        }

        var account = accounts
                .findById(userId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.UNAUTHENTICATED));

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

    @Override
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
            var opt = jwtParser.parse(accessToken);
            if (opt.isPresent()) {
                userId = opt.get().userId();
                String hash = jwtParser.hash(accessToken);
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

    private AuthenticationSessionResponse rotateAndBuildResponse(
            RefreshTokenSessionEntity old,
            AuthenticationAccountPort.AccountInfo account,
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

        Set<String> roles = authorization.rolesOf(old.getUserId());
        Set<UUID> teams = authorization.teamIdsOf(old.getUserId());

        var access = jwtIssuer.issueAccess(
                old.getUserId(), account.email(), roles, teams, old.getFamilyId(), organizationId);

        audit.tokenRefreshed(old.getUserId());

        return buildResponse(access, newRaw, expires, account, roles, teams, organizationId);
    }

    private AuthenticationSessionResponse createNewSession(
            AuthenticationAccountPort.AccountInfo account,
            UUID organizationId,
            String ipAddress,
            String userAgent,
            Instant now) {

        UUID familyId = UUID.randomUUID();
        Set<String> roles = authorization.rolesOf(account.id());
        Set<UUID> teams = authorization.teamIdsOf(account.id());

        var access = jwtIssuer.issueAccess(
                account.id(), account.email(), roles, teams, familyId, organizationId);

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
            JwtIssuerPort.IssuedToken access,
            String rawRefresh,
            Instant refreshExpires,
            AuthenticationAccountPort.AccountInfo account,
            Set<String> roles,
            Set<UUID> teams,
            UUID organizationId) {

        String organizationName = organizations.listActiveOrganizations(account.id()).stream()
                .filter(o -> o.id().equals(organizationId))
                .map(AuthenticationOrganizationPort.OrganizationSummary::name)
                .findFirst()
                .orElse(null);

        List<AuthenticationSessionResponse.AvailableOrganization> availableOrganizations = organizations
                .listActiveOrganizations(account.id()).stream()
                .map(
                        o -> new AuthenticationSessionResponse.AvailableOrganization(
                                o.id(), o.name(), o.slug(), o.role()))
                .toList();

        var defaultEnv = environments.findDefaultForOrganization(organizationId).orElse(null);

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
                availableOrganizations);
    }

    private UUID resolveFallbackOrganization(AuthenticationAccountPort.AccountInfo account) {
        return organizations
                .findFirstActiveOrganizationId(account.id())
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.UNAUTHENTICATED, "NO_ACTIVE_ORGANIZATION"));
    }

    private static Instant min(Instant a, Instant b) {
        return a.isBefore(b) ? a : b;
    }

    private boolean isDisabled(AuthenticationAccountPort.AccountInfo account) {
        return account.status() != null && "disabled".equalsIgnoreCase(account.status().trim());
    }
}