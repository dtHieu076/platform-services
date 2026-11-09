package com.workflowplatform.core.identityaccess.authentication.scheduler;

import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthenticationCleanupScheduler {

    private final AuthenticationService authenticationService;

    @Scheduled(cron = "${platform.security.session.cleanup-cron:0 15 * * * *}")
    public void run() {
        authenticationService.cleanupExpired();
    }
}