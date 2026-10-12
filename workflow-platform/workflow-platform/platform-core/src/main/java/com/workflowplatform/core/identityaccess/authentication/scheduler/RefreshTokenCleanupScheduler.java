package com.workflowplatform.core.identityaccess.authentication.scheduler;

import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationCleanupService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupScheduler {

  private final AuthenticationCleanupService cleanup;

  @Scheduled(cron = "${platform.security.session.cleanup-cron:0 15 * * * *}")
  public void run() {
    cleanup.cleanupExpired();
  }
}
