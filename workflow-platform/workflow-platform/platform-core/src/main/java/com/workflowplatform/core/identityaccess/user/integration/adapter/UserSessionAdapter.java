package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.user.integration.UserSessionPort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserSessionAdapter implements UserSessionPort {

  private static final String REVOKE_REASON = "bulk-user-revoke";

  private final RefreshTokenSessionRepository refreshTokens;
  private final ClockPort clock;

  public UserSessionAdapter(RefreshTokenSessionRepository refreshTokens, ClockPort clock) {
    this.refreshTokens = Objects.requireNonNull(refreshTokens, "refreshTokens");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public void invalidateAllSessions(UUID userId) {
    if (userId == null) {
      return;
    }
    Instant now = clock.now();
    refreshTokens.revokeAllByUserId(userId, now, REVOKE_REASON);
  }
}
