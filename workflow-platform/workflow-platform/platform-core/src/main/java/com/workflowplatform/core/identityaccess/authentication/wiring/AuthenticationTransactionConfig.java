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
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LogoutUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.RefreshAuthenticationTokenUseCase;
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
import com.workflowplatform.core.identityaccess.authentication.application.usecase.LogoutHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.RefreshAuthenticationTokenHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.StartSsoAuthorizeHandler;
import com.workflowplatform.core.identityaccess.authentication.application.usecase.TestSsoConnectionHandler;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.BruteForceProtectionPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.DisabledAccountPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.LocalLoginPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.LogoutPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoAuthorizePolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoAutoProvisioningPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoCallbackPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoConfigurationPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.TokenRefreshPolicy;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalCleanupExpiredAuthenticationStateUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalCompleteSsoCallbackUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalConfigureSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalDisableSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalLocalLoginUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalLogoutUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalRefreshAuthenticationTokenUseCase;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction.TransactionalStartSsoAuthorizeUseCase;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.AuthenticationRestMapper;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.SsoRestMapper;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.TokenRestMapper;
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
            AuthenticationViewMapper mapper) {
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
                        mapper));
    }

    @Bean
    public RefreshAuthenticationTokenUseCase refreshAuthenticationTokenUseCase(
            AuthenticationTokenParserPort parser,
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationAccountRepositoryPort accounts,
            AuthenticationAuthorizationPort authorization,
            AuthenticationTokenIssuerPort issuer,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            TokenRefreshPolicy refreshPolicy,
            DisabledAccountPolicy disabledPolicy) {
        return new TransactionalRefreshAuthenticationTokenUseCase(
                new RefreshAuthenticationTokenHandler(
                        parser,
                        revokedTokens,
                        accounts,
                        authorization,
                        issuer,
                        audit,
                        clock,
                        refreshPolicy,
                        disabledPolicy));
    }

    @Bean
    public LogoutUseCase logoutUseCase(
            AuthenticationTokenParserPort parser,
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            LogoutPolicy logoutPolicy) {
        return new TransactionalLogoutUseCase(
                new LogoutHandler(
                        parser,
                        revokedTokens,
                        audit,
                        clock,
                        logoutPolicy));
    }

    @Bean
    public GetSsoConfigurationUseCase getSsoConfigurationUseCase(
            SsoConfigurationRepositoryPort repo) {
        return new GetSsoConfigurationHandler(repo);
    }

    @Bean
    public ConfigureSsoUseCase configureSsoUseCase(
            SsoConfigurationRepositoryPort repo,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            SsoConfigurationPolicy policy,
            SsoConfigurationViewMapper mapper) {
        return new TransactionalConfigureSsoUseCase(
                new ConfigureSsoHandler(repo, audit, clock, policy, mapper));
    }

    @Bean
    public DisableSsoUseCase disableSsoUseCase(
            SsoConfigurationRepositoryPort repo,
            AuthenticationAuditPort audit,
            AuthenticationClockPort clock,
            SsoConfigurationViewMapper mapper) {
        return new TransactionalDisableSsoUseCase(
                new DisableSsoHandler(repo, audit, clock, mapper));
    }

    @Bean
    public TestSsoConnectionUseCase testSsoConnectionUseCase(
            SsoDiscoveryPort discovery,
            AuthenticationAuditPort audit) {
        return new TestSsoConnectionHandler(discovery, audit);
    }

    @Bean
    public StartSsoAuthorizeUseCase startSsoAuthorizeUseCase(
            SsoConfigurationRepositoryPort configRepo,
            SsoLoginStateRepositoryPort states,
            PkceGeneratorPort pkce,
            AuthenticationClockPort clock,
            SsoAuthorizePolicy policy) {
        return new TransactionalStartSsoAuthorizeUseCase(
                new StartSsoAuthorizeHandler(configRepo, states, pkce, clock, policy));
    }

    @Bean
    public CompleteSsoCallbackUseCase completeSsoCallbackUseCase(
            SsoConfigurationRepositoryPort configRepo,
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
                        configRepo,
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
        return new GetRevokedTokenStatusHandler(parser, revokedTokens);
    }

    @Bean
    public CleanupExpiredAuthenticationStateUseCase cleanupExpiredAuthenticationStateUseCase(
            RevokedTokenRepositoryPort revokedTokens,
            SsoLoginStateRepositoryPort states,
            LoginFailureRepositoryPort failures) {
        return new TransactionalCleanupExpiredAuthenticationStateUseCase(
                new CleanupExpiredAuthenticationStateHandler(revokedTokens, states, failures));
    }

    @Bean
    public AuthenticationRestMapper authenticationRestMapper() {
        return new AuthenticationRestMapper();
    }

    @Bean
    public TokenRestMapper tokenRestMapper() {
        return new TokenRestMapper();
    }

    @Bean
    public SsoRestMapper ssoRestMapper() {
        return new SsoRestMapper();
    }
}