package com.workflowplatform.core.identityaccess.authentication.service.impl;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.entity.RefreshTokenSessionEntity;
import com.workflowplatform.core.identityaccess.authentication.entity.RevokedTokenEntity;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAccountPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuthorizationPort;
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
  private final AuthenticationAuditPort audit;
  private final AuthenticationSessionProperties props;
  private final ClockPort clock;

  // ============================================================
  // 1. REFRESH
  // ============================================================

  @Override
  public AuthenticationSessionResponse refresh(
      String rawRefreshToken, String ipAddress, String userAgent) {

    if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
      throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Refresh token không hợp lệ");
    }

    Instant now = clock.now();
    String hash = refreshGenerator.hash(rawRefreshToken);

    RefreshTokenSessionEntity old =
        refreshTokens
            .findByTokenHashForUpdate(hash)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.UNAUTHENTICATED, "Refresh token không hợp lệ"));

    // Detect reuse of rotated token → revoke whole family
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

    var account =
        accounts
            .findById(old.getUserId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.UNAUTHENTICATED, "Tài khoản không còn khả dụng"));

    if (account.deletedAt() != null || isDisabled(account)) {
      refreshTokens.revokeFamily(old.getFamilyId(), now, "ACCOUNT_DISABLED");
      throw BusinessException.of(
          ErrorCode.UNAUTHENTICATED, "Tài khoản không còn khả dụng");
    }

    // Rotate
    String newRaw = refreshGenerator.generate();
    UUID nextId = UUID.randomUUID();
    Instant expires =
        min(now.plus(props.refreshTokenTtl()), old.getAbsoluteExpiresAt());

    old.rotate(nextId, now);
    refreshTokens.save(old);

    refreshTokens.save(
        RefreshTokenSessionEntity.create(
            nextId,
            old.getUserId(),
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

    var access =
        jwtIssuer.issueAccess(
            old.getUserId(), account.email(), roles, teams, old.getFamilyId());

    audit.tokenRefreshed(old.getUserId());

    return AuthenticationMapper.toSessionResponse(
        access.token(),
        access.expiresAt(),
        newRaw,                     // ← NEW: raw refresh vừa sinh để controller set cookie
        expires,
        old.getUserId(),
        account.email(),
        account.displayName(),
        roles,
        teams,
        account.mustChangePassword());
  }

  // ============================================================
  // 2. LOGOUT
  // ============================================================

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

  private static Instant min(Instant a, Instant b) {
    return a.isBefore(b) ? a : b;
  }

  private boolean isDisabled(AuthenticationAccountPort.AccountInfo account) {
    return account.status() != null && "disabled".equalsIgnoreCase(account.status().trim());
  }
}
