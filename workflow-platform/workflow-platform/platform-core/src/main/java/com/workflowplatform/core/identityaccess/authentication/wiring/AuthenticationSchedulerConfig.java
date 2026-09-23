package com.workflowplatform.core.identityaccess.authentication.wiring;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.scheduler.RevokedTokenCleanupScheduler;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.scheduler.RefreshTokenCleanupScheduler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class AuthenticationSchedulerConfig {

    @Bean
    public RevokedTokenCleanupScheduler revokedTokenCleanupScheduler(
            RevokedTokenRepositoryPort revokedTokenRepositoryPort,
            AuthenticationClockPort authenticationClockPort) {
        return new RevokedTokenCleanupScheduler(
                revokedTokenRepositoryPort,
                authenticationClockPort);
    }
    @Bean RefreshTokenCleanupScheduler refreshTokenCleanupScheduler(RefreshTokenRepositoryPort r,AuthenticationClockPort c){return new RefreshTokenCleanupScheduler(r,c);}
}