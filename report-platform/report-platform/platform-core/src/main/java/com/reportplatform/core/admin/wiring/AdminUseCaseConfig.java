package com.reportplatform.core.admin.wiring;

import com.reportplatform.core.admin.application.port.in.*;
import com.reportplatform.core.admin.application.port.out.*;
import com.reportplatform.core.admin.application.usecase.*;
import com.reportplatform.core.admin.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AdminUseCaseConfig {

    @Bean
    CreateAdminUseCase createAdminUseCase(AdminRepository r, AdminEventPublisher p, PasswordHasher h) {
        return new TransactionalCreateAdminUseCase(new CreateAdminUseCaseImpl(r, p, h));
    }

    @Bean
    LoginUseCase loginUseCase(AdminRepository r, PasswordHasher h, JwtIssuer j, AdminEventPublisher p) {
        return new TransactionalLoginUseCase(new LoginUseCaseImpl(r, h, j, p));
    }

    @Bean
    ChangePasswordUseCase changePasswordUseCase(AdminRepository r, PasswordHasher h) {
        return new TransactionalChangePasswordUseCase(new ChangePasswordUseCaseImpl(r, h));
    }

    @Bean
    UpdateAdminStatusUseCase updateAdminStatusUseCase(AdminRepository r) {
        return new TransactionalUpdateAdminStatusUseCase(new UpdateAdminStatusUseCaseImpl(r));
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
