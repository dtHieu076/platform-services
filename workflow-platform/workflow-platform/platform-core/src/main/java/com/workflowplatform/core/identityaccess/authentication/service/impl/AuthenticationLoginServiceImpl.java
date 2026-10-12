package com.workflowplatform.core.identityaccess.authentication.service.impl;

import com.workflowplatform.core.identityaccess.authentication.dto.request.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.entity.LoginFailureEntity;
import com.workflowplatform.core.identityaccess.authentication.entity.RefreshTokenSessionEntity;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAccountPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.integration.PasswordEncoderPort;
import com.workflowplatform.core.identityaccess.authentication.integration.RefreshTokenGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.mapper.AuthenticationMapper;
import com.workflowplatform.core.identityaccess.authentication.policy.BruteForceProtectionPolicy;
import com.workflowplatform.core.identityaccess.authentication.policy.LocalLoginPolicy;
import com.workflowplatform.core.identityaccess.authentication.repository.LoginFailureRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationLoginService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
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

  @Override
  public AuthenticationSessionResponse login(
      LocalLoginRequest request, String ipAddress, String userAgent) {

    Instant now = clock.now();
    String email = request.email().trim().toLowerCase();

    // 1. Check brute-force lock
    checkNotLocked(email, now);

    // 2. Lookup account
    var accountOpt = accounts.findByEmail(email);
    if (accountOpt.isEmpty()) {
      passwords.performDummyMatch(request.password());
      recordFailure(email, ipAddress, userAgent, now);
      throwGeneric();
    }

    var account = accountOpt.orElseThrow();

    // 3. State checks — anti-enumeration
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

    // 4. Password check
    if (!passwords.matches(request.password(), account.passwordHash())) {
      recordFailure(email, ipAddress, userAgent, now);
      loginPolicy.validateCredentialResult(false);
    }

    // 5. Success path
    loginFailures.deleteByEmail(email);
    accounts.markLogin(account.id(), now);

    Set<String> roles = authorization.rolesOf(account.id());
    Set<UUID> teamIds = authorization.teamIdsOf(account.id());

    UUID familyId = UUID.randomUUID();
    var access =
        jwtIssuer.issueAccess(account.id(), account.email(), roles, teamIds, familyId);

    String rawRefresh = refreshGenerator.generate();
    String tokenHash = refreshGenerator.hash(rawRefresh);
    Instant refreshExpires = now.plus(sessionProperties.refreshTokenTtl());
    Instant absoluteExpires = now.plus(sessionProperties.absoluteSessionTtl());

    refreshTokens.save(
        RefreshTokenSessionEntity.create(
            UUID.randomUUID(),
            account.id(),
            tokenHash,
            familyId,
            null,
            now,
            refreshExpires,
            absoluteExpires,
            ipAddress,
            userAgent));

    audit.loginSucceeded(account.id(), account.email(), ipAddress, userAgent);

    return AuthenticationMapper.toSessionResponse(
        access.token(),
        access.expiresAt(),
        rawRefresh,                 // ← NEW: raw refresh để controller set cookie
        refreshExpires,
        account.id(),
        account.email(),
        account.displayName(),
        roles,
        teamIds,
        account.mustChangePassword());
  }

  // ============================================================
  // PRIVATE
  // ============================================================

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
    LoginFailureEntity entity =
        loginFailures
            .findByEmail(email)
            .orElseGet(() -> LoginFailureEntity.create(email, ip, now));

    // Reset window nếu quá cũ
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
