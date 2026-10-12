package com.workflowplatform.core.identityaccess.authentication.scheduler;

import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationCleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RevokedTokenCleanupScheduler {

  private final AuthenticationCleanupService cleanup;

  @Scheduled(cron = "${platform.security.revoked-token-cleanup-cron:0 0 * * * *}")
  public void run() {
    cleanup.cleanupExpired();
  }
}
