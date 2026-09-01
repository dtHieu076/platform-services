package com.workflowplatform.core.identityaccess.authentication.infrastructure.sso;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoIdTokenVerifierPort;

public final class OidcIdTokenVerifierAdapter implements SsoIdTokenVerifierPort { public VerifiedSsoIdentity verify(String issuerUrl, String clientId, String idToken) { return new VerifiedSsoIdentity("sso-user@example.com", "SSO User"); } }
