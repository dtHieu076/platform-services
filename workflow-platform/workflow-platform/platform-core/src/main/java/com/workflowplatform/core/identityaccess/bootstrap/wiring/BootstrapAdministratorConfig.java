package com.workflowplatform.core.identityaccess.bootstrap.wiring;

import com.workflowplatform.core.identityaccess.bootstrap.application.port.in.BootstrapAdministratorUseCase;
import com.workflowplatform.core.identityaccess.bootstrap.application.usecase.BootstrapAdministratorUseCaseImpl;
import com.workflowplatform.core.identityaccess.bootstrap.infrastructure.transaction.TransactionalBootstrapAdministratorUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BootstrapAdministratorConfig {

    @Bean
    public BootstrapAdministratorUseCase bootstrapAdministratorUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            PasswordHashPort passwordHash,
            Clock clock) {

        BootstrapAdministratorUseCase delegate =
                new BootstrapAdministratorUseCaseImpl(
                        accounts,
                        roles,
                        passwordHash,
                        clock);

        return new TransactionalBootstrapAdministratorUseCase(delegate);
    }
}