package com.workflowplatform.core.identityaccess.authentication.wiring;

import com.workflowplatform.core.identityaccess.authentication.application.mapper.AuthenticationViewMapper;
import com.workflowplatform.core.identityaccess.authentication.application.mapper.SsoConfigurationViewMapper;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.CleanupExpiredAuthenticationStateUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.CompleteSsoCallbackUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.ConfigureSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.DisableSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.GetRevokedTokenStatusUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.GetSsoConfigurationUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LocalLoginUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LogoutAuthenticationSessionUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.RefreshAuthenticationSessionUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.StartSsoAuthorizeUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.TestSsoConnectionUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationCredentialPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenParserPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.LoginFailureRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.PkceGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoConfigurationRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoDiscoveryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoIdTokenVerifierPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoLoginStateRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoTokenExchangePort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoUserProvisioningPort;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.CleanupExpiredAuthenticationStateHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.CompleteSsoCallbackHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.ConfigureSsoHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.DisableSsoHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.GetRevokedTokenStatusHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.GetSsoConfigurationHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.LocalLoginHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.LogoutAuthenticationSessionHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.RefreshAuthenticationSessionHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.StartSsoAuthorizeHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.TestSsoConnectionHandler;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.BruteForceProtectionPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.DisabledAccountPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.LocalLoginPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoAuthorizePolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoAutoProvisioningPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoCallbackPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoConfigurationPolicy;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalCleanupExpiredAuthenticationStateUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalCompleteSsoCallbackUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalConfigureSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalDisableSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalLocalLoginUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalLogoutAuthenticationSessionUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalRefreshAuthenticationSessionUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalStartSsoAuthorizeUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.web.cookie.RefreshTokenCookieFactory;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.AuthenticationRestMapper;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.AuthenticationSessionRestMapper;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.SsoRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuthenticationTransactionConfig {

    @Bean
    public LocalLoginUseCase localLoginUseCase(
            AuthenticationAccountRepositoryPort accounts,
            AuthenticationCredentialPort credentials,
            AuthenticationAuthorizationPort authorization,
            AuthenticationTokenIssuerPort tokenIssuer,
            LoginFailureRepositoryPort loginFailures,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            BruteForceProtectionPolicy bruteForcePolicy,
            DisabledAccountPolicy disabledPolicy,
            LocalLoginPolicy loginPolicy,
            AuthenticationViewMapper mapper,
            RefreshTokenRepositoryPort refreshTokens,
            RefreshTokenGeneratorPort refreshTokenGenerator,
            AuthenticationSessionProperties sessionProperties) {

        return new TransactionalLocalLoginUseCase(
                new LocalLoginHandler(
                        accounts,
                        credentials,
                        authorization,
                        tokenIssuer,
                        loginFailures,
                        audit,
                        clock,
                        bruteForcePolicy,
                        disabledPolicy,
                        loginPolicy,
                        mapper,
                        refreshTokens,
                        refreshTokenGenerator,
                        sessionProperties));
    }

    @Bean
    public RefreshAuthenticationSessionUseCase refreshAuthenticationSessionUseCase(
            RefreshTokenRepositoryPort refreshTokens,
            RefreshTokenGeneratorPort refreshTokenGenerator,
            AuthenticationAccountRepositoryPort accounts,
            AuthenticationAuthorizationPort authorization,
            AuthenticationTokenIssuerPort tokenIssuer,
            AuthenticationClockPort clock,
            AuthenticationSessionProperties sessionProperties,
            AuthenticationAuditPort audit) {

        RefreshAuthenticationSessionUseCase handler = new RefreshAuthenticationSessionHandler(
                refreshTokens,
                refreshTokenGenerator,
                accounts,
                authorization,
                tokenIssuer,
                clock,
                sessionProperties,
                audit);

        return new TransactionalRefreshAuthenticationSessionUseCase(handler);
    }

    @Bean
    public LogoutAuthenticationSessionUseCase logoutAuthenticationSessionUseCase(
            RefreshTokenRepositoryPort refreshTokens,
            RefreshTokenGeneratorPort refreshTokenGenerator,
            AuthenticationTokenParserPort tokenParser,
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationClockPort clock,
            AuthenticationAuditPort audit) {

        LogoutAuthenticationSessionUseCase handler = new LogoutAuthenticationSessionHandler(
                refreshTokens,
                refreshTokenGenerator,
                tokenParser,
                revokedTokens,
                clock,
                audit);

        return new TransactionalLogoutAuthenticationSessionUseCase(handler);
    }

    @Bean
    public GetSsoConfigurationUseCase getSsoConfigurationUseCase(
            SsoConfigurationRepositoryPort repository) {

        return new GetSsoConfigurationHandler(repository);
    }

    @Bean
    public ConfigureSsoUseCase configureSsoUseCase(
            SsoConfigurationRepositoryPort repository,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            SsoConfigurationPolicy policy,
            SsoConfigurationViewMapper mapper) {

        return new TransactionalConfigureSsoUseCase(
                new ConfigureSsoHandler(
                        repository,
                        audit,
                        clock,
                        policy,
                        mapper));
    }

    @Bean
    public DisableSsoUseCase disableSsoUseCase(
            SsoConfigurationRepositoryPort repository,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            SsoConfigurationViewMapper mapper) {

        return new TransactionalDisableSsoUseCase(
                new DisableSsoHandler(
                        repository,
                        audit,
                        clock,
                        mapper));
    }

    @Bean
    public TestSsoConnectionUseCase testSsoConnectionUseCase(
            SsoDiscoveryPort discovery,
            AuthenticationAuditPort audit) {

        return new TestSsoConnectionHandler(
                discovery,
                audit);
    }

    @Bean
    public StartSsoAuthorizeUseCase startSsoAuthorizeUseCase(
            SsoConfigurationRepositoryPort configurationRepository,
            SsoLoginStateRepositoryPort states,
            PkceGeneratorPort pkce,
            AuthenticationClockPort clock,
            SsoAuthorizePolicy policy) {

        return new TransactionalStartSsoAuthorizeUseCase(
                new StartSsoAuthorizeHandler(
                        configurationRepository,
                        states,
                        pkce,
                        clock,
                        policy));
    }

    @Bean
    public CompleteSsoCallbackUseCase completeSsoCallbackUseCase(
            SsoConfigurationRepositoryPort configurationRepository,
            SsoLoginStateRepositoryPort states,
            SsoTokenExchangePort exchange,
            SsoIdTokenVerifierPort verifier,
            SsoUserProvisioningPort provisioning,
            AuthenticationAuthorizationPort authorization,
            AuthenticationTokenIssuerPort tokenIssuer,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            SsoCallbackPolicy callbackPolicy,
            SsoAutoProvisioningPolicy provisioningPolicy) {

        return new TransactionalCompleteSsoCallbackUseCase(
                new CompleteSsoCallbackHandler(
                        configurationRepository,
                        states,
                        exchange,
                        verifier,
                        provisioning,
                        authorization,
                        tokenIssuer,
                        audit,
                        clock,
                        callbackPolicy,
                        provisioningPolicy));
    }

    @Bean
    public GetRevokedTokenStatusUseCase getRevokedTokenStatusUseCase(
            AuthenticationTokenParserPort parser,
            RevokedTokenRepositoryPort revokedTokens) {

        return new GetRevokedTokenStatusHandler(
                parser,
                revokedTokens);
    }

    @Bean
    public CleanupExpiredAuthenticationStateUseCase cleanupExpiredAuthenticationStateUseCase(
            RevokedTokenRepositoryPort revokedTokens,
            SsoLoginStateRepositoryPort states,
            LoginFailureRepositoryPort failures) {

        return new TransactionalCleanupExpiredAuthenticationStateUseCase(
                new CleanupExpiredAuthenticationStateHandler(
                        revokedTokens,
                        states,
                        failures));
    }

    @Bean
    public AuthenticationRestMapper authenticationRestMapper() {
        return new AuthenticationRestMapper();
    }

    @Bean
    public SsoRestMapper ssoRestMapper() {
        return new SsoRestMapper();
    }

    @Bean
    public AuthenticationSessionRestMapper authenticationSessionRestMapper() {
        return new AuthenticationSessionRestMapper();
    }

    @Bean
    public RefreshTokenCookieFactory refreshTokenCookieFactory(
            AuthenticationSessionProperties properties) {

        return new RefreshTokenCookieFactory(properties);
    }
}