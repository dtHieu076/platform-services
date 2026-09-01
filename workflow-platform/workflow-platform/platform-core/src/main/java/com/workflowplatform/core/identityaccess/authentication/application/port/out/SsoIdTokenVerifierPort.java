package com.workflowplatform.core.identityaccess.authentication.application.port.out;

public interface SsoIdTokenVerifierPort {
    VerifiedSsoIdentity verify(String issuerUrl, String clientId, String idToken);
    record VerifiedSsoIdentity(String email, String displayName) {}
}
