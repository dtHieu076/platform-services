package com.workflowplatform.core.identityaccess.user.wiring;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.CurrentUserPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.infrastructure.security.CurrentUserAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.security.PasswordHashAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.security.UserSessionAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class UserSecurityConfig {

    @Bean
    public PasswordHashPort userPasswordHashPort(PasswordEncoder encoder) {
        return new PasswordHashAdapter(encoder);
    }

    @Bean
    public CurrentUserPort currentUserPort() {
        return new CurrentUserAdapter();
    }

    @Bean
    public UserSessionPort userSessionPort(
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationClockPort clock) {
        return new UserSessionAdapter(revokedTokens, clock);
    }
}
