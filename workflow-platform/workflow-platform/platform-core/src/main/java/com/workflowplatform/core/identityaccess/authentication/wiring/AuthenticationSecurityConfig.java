package com.workflowplatform.core.identityaccess.authentication.wiring;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationCredentialPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationRequestContextPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenParserPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.request.AuthenticationRequestContextAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt.JwtAuthenticationTokenIssuerAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt.JwtAuthenticationTokenParserAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt.JwtRequestAuthenticationResolver;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.security.password.BCryptAuthenticationCredentialAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.security.token.SecureRefreshTokenGeneratorAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.time.AuthenticationClockAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.web.security.JwtAuthenticationFilter;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import com.workflowplatform.core.platform.security.context.SecurityContextActorWriter;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@EnableConfigurationProperties(AuthenticationSessionProperties.class)
public class AuthenticationSecurityConfig {

    @Bean
    public AuthenticationCredentialPort authenticationCredentialPort(
            PasswordEncoder encoder) {

        return new BCryptAuthenticationCredentialAdapter(encoder);
    }

    @Bean
    public AuthenticationClockPort authenticationClockPort(
            ClockPort clockPort) {

        return new AuthenticationClockAdapter(clockPort);
    }

    @Bean
    public AuthenticationTokenIssuerPort authenticationTokenIssuerPort(
            JwtService jwtService,
            AuthenticationClockPort clock,
            AuthenticationSessionProperties properties) {

        return new JwtAuthenticationTokenIssuerAdapter(
                jwtService,
                clock,
                properties);
    }

    @Bean
    public RefreshTokenGeneratorPort refreshTokenGeneratorPort(
            AuthenticationSessionProperties properties) {

        return new SecureRefreshTokenGeneratorAdapter(properties);
    }

    @Bean
    public AuthenticationTokenParserPort authenticationTokenParserPort(
            JwtService jwtService) {

        return new JwtAuthenticationTokenParserAdapter(jwtService);
    }

    @Bean
    public AuthenticationRequestContextPort authenticationRequestContextPort() {
        return new AuthenticationRequestContextAdapter();
    }

    @Bean
    public JwtRequestAuthenticationResolver jwtRequestAuthenticationResolver(
            AuthenticationTokenParserPort parser,
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationAccountRepositoryPort accounts,
            AuthenticationAuthorizationPort authorization,
            AuthenticationClockPort clock) {

        return new JwtRequestAuthenticationResolver(
                parser,
                revokedTokens,
                accounts,
                authorization,
                clock);
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
            JwtRequestAuthenticationResolver resolver,
            SecurityContextActorWriter contextWriter) {

        return new JwtAuthenticationFilter(
                resolver,
                contextWriter);
    }
}