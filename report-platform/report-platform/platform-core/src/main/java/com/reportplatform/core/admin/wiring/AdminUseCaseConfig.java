package com.reportplatform.core.admin.wiring;

import com.reportplatform.core.admin.application.port.in.*;
import com.reportplatform.core.admin.application.port.out.*;
import com.reportplatform.core.admin.application.usecase.*;
import com.reportplatform.core.admin.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class AdminUseCaseConfig {

    @Bean
    CreateAdminUseCase createAdminUseCase(AdminRepository r, AdminEventPublisher p, PasswordHasher h) {
        return new TransactionalCreateAdminUseCase(new CreateAdminUseCaseImpl(r, p, h));
    }

    /** US-01: KHÔNG bọc Transactional (persist qua AdminSecurityStateRecorder REQUIRES_NEW). */
    @Bean
    LoginUseCase loginUseCase(AdminRepository r, PasswordHasher h, JwtIssuer j,
                              LockoutPolicyPort lockoutPolicyPort,
                              AdminSecurityStateRecorder recorder, Clock systemClock) {
        return new LoginUseCaseImpl(r, h, j, lockoutPolicyPort, recorder, systemClock);
    }

    @Bean
    ChangePasswordUseCase changePasswordUseCase(AdminRepository r, PasswordHasher h,
                                                AdminEventPublisher p) {
        return new TransactionalChangePasswordUseCase(new ChangePasswordUseCaseImpl(r, h, p));
    }

    /** US-02: guard self-disable + last-super-admin + audit. */
    @Bean
    UpdateAdminStatusUseCase updateAdminStatusUseCase(AdminRepository r, AdminEventPublisher p,
                                                      CurrentAdminProvider currentAdminProvider) {
        return new TransactionalUpdateAdminStatusUseCase(
                new UpdateAdminStatusUseCaseImpl(r, p, currentAdminProvider));
    }

    @Bean
    GetAdminUseCase getAdminUseCase(AdminReadModel rm) {
        return new GetAdminUseCaseImpl(rm);
    }

    @Bean
    ListAdminsUseCase listAdminsUseCase(AdminReadModel rm) {
        return new ListAdminsUseCaseImpl(rm);
    }
}
