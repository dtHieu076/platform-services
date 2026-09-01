package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.authentication.application.command.*;
import com.workflowplatform.core.identityaccess.authentication.application.query.TestSsoConnectionQuery;
import com.workflowplatform.core.identityaccess.authentication.application.view.*;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.*;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response.*;
import java.util.UUID;

public final class SsoRestMapper {
    public ConfigureSsoCommand toCommand(ConfigureSsoRequest r) { return new ConfigureSsoCommand(r.provider(), r.issuerUrl(), r.clientId(), r.clientSecret(), r.redirectUri(), r.enabled(), r.testSucceeded(), r.confirmed()); }
    public DisableSsoCommand toCommand(UUID actorId, DisableSsoRequest r) { return new DisableSsoCommand(actorId, r.reason()); }
    public TestSsoConnectionQuery toQuery(TestSsoConnectionRequest r) { return new TestSsoConnectionQuery(r.issuerUrl()); }
    public CompleteSsoCallbackCommand toCommand(CompleteSsoCallbackRequest r) { return new CompleteSsoCallbackCommand(r.code(), r.state(), r.redirectUri()); }
    public SsoConfigurationResponse toResponse(SsoConfigurationView v) { return new SsoConfigurationResponse(v.configured(),v.enabled(),v.provider(),v.issuerUrl(),v.clientIdMasked()); }
    public SsoConnectionTestResponse toResponse(SsoConnectionTestView v) { return new SsoConnectionTestResponse(v.success(),v.message(),v.latencyMs()); }
    public SsoAuthorizeRedirectResponse toResponse(SsoAuthorizeRedirectView v) { return new SsoAuthorizeRedirectResponse(v.redirectUrl(),v.state()); }
    public SsoCallbackResponse toResponse(SsoCallbackView v) { return new SsoCallbackResponse(v.token(),v.redirectUrl(),v.userId(),v.email()); }
}
