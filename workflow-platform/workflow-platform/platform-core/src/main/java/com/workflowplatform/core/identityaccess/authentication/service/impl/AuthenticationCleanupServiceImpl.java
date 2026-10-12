package com.workflowplatform.core.identityaccess.authentication.service.impl;

import com.workflowplatform.core.identityaccess.authentication.repository.LoginFailureRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.RevokedTokenRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.SsoLoginStateRepository;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationCleanupService;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthenticationCleanupServiceImpl implements AuthenticationCleanupService {

  private final RevokedTokenRepository revokedTokens;
  private final SsoLoginStateRepository loginStates;
  private final LoginFailureRepository loginFailures;
  private final RefreshTokenSessionRepository refreshTokens;
  private final ClockPort clock;

  @Override
  public void cleanupExpired() {
    Instant now = clock.now();
    revokedTokens.deleteByExpiryAtBefore(now);
    loginStates.deleteByExpiresAtBefore(now);
    loginFailures.deleteExpiredLocks(now);
    refreshTokens.deleteExpired(now);
  }
}
