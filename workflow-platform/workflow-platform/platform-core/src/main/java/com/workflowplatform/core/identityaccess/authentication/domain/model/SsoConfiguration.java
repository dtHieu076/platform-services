package com.workflowplatform.core.identityaccess.authentication.domain.model;

import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.*;
import java.time.Instant;

public final class SsoConfiguration {
    private final SsoProvider provider; private final IssuerUrl issuerUrl; private final ClientId clientId; private final ClientSecret clientSecret; private final RedirectUri redirectUri; private final boolean enabled; private final Instant updatedAt;
    public SsoConfiguration(SsoProvider provider, IssuerUrl issuerUrl, ClientId clientId, ClientSecret clientSecret, RedirectUri redirectUri, boolean enabled, Instant updatedAt) { this.provider=provider; this.issuerUrl=issuerUrl; this.clientId=clientId; this.clientSecret=clientSecret; this.redirectUri=redirectUri; this.enabled=enabled; this.updatedAt=updatedAt; }
    public SsoConfiguration disable(Instant now) { return new SsoConfiguration(provider, issuerUrl, clientId, clientSecret, redirectUri, false, now); }
    public SsoProvider provider() { return provider; } public IssuerUrl issuerUrl() { return issuerUrl; } public ClientId clientId() { return clientId; } public ClientSecret clientSecret() { return clientSecret; } public RedirectUri redirectUri() { return redirectUri; } public boolean enabled() { return enabled; } public Instant updatedAt() { return updatedAt; }
}
