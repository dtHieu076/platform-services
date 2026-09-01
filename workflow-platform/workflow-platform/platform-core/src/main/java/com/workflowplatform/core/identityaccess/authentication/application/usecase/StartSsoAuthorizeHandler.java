package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.StartSsoAuthorizeCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.StartSsoAuthorizeUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.*;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoAuthorizeRedirectView;
import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoLoginState;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoAuthorizePolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.*;
import java.time.Duration;
import java.util.UUID;

public final class StartSsoAuthorizeHandler implements StartSsoAuthorizeUseCase {
    private final SsoConfigurationRepositoryPort configRepo; private final SsoLoginStateRepositoryPort states; private final PkceGeneratorPort pkce; private final AuthenticationClockPort clock; private final SsoAuthorizePolicy policy;
    public StartSsoAuthorizeHandler(SsoConfigurationRepositoryPort configRepo, SsoLoginStateRepositoryPort states, PkceGeneratorPort pkce, AuthenticationClockPort clock, SsoAuthorizePolicy policy) { this.configRepo=configRepo; this.states=states; this.pkce=pkce; this.clock=clock; this.policy=policy; }
    public SsoAuthorizeRedirectView execute(StartSsoAuthorizeCommand command) { var config=configRepo.findCurrent().orElseThrow(); policy.validateEnabled(config.enabled()); var pair=pkce.generate(); String state=UUID.randomUUID().toString(); states.save(new SsoLoginState(UUID.randomUUID(), OidcState.of(state), PkceVerifier.of(pair.verifier()), PkceChallenge.of(pair.challenge()), RedirectUri.of(command.redirectUri()), clock.now().plus(Duration.ofMinutes(10)), clock.now())); String redirect=config.issuerUrl().value()+"/authorize?response_type=code&client_id="+config.clientId().value()+"&redirect_uri="+command.redirectUri()+"&state="+state+"&code_challenge="+pair.challenge()+"&code_challenge_method=S256"; return new SsoAuthorizeRedirectView(redirect,state); }
}
