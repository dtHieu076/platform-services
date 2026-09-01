package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.ConfigureSsoCommand;
import com.workflowplatform.core.identityaccess.authentication.application.mapper.SsoConfigurationViewMapper;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.ConfigureSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.*;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;
import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoConfiguration;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.SsoConfigurationPolicy;
import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.*;

public final class ConfigureSsoHandler implements ConfigureSsoUseCase {
    private final SsoConfigurationRepositoryPort repo; private final AuthenticationAuditPort audit; private final AuthenticationClockPort clock; private final SsoConfigurationPolicy policy; private final SsoConfigurationViewMapper mapper;
    public ConfigureSsoHandler(SsoConfigurationRepositoryPort repo, AuthenticationAuditPort audit, AuthenticationClockPort clock, SsoConfigurationPolicy policy, SsoConfigurationViewMapper mapper) { this.repo=repo; this.audit=audit; this.clock=clock; this.policy=policy; this.mapper=mapper; }
    public SsoConfigurationView execute(ConfigureSsoCommand command) { policy.validate(command.testSucceeded(), command.confirmed()); var config = new SsoConfiguration(SsoProvider.from(command.provider()), IssuerUrl.of(command.issuerUrl()), ClientId.of(command.clientId()), ClientSecret.of(command.clientSecret()), RedirectUri.of(command.redirectUri()), command.enabled(), clock.now()); var saved=repo.save(config); audit.ssoConfigured(null, saved.provider().name(), saved.issuerUrl().value()); return mapper.toView(saved); }
}
