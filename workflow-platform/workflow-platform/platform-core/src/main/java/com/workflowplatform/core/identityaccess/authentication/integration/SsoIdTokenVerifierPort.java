package com.workflowplatform.core.identityaccess.authentication.integration;

public interface SsoIdTokenVerifierPort {

  VerifiedIdentity verify(String issuerUrl, String clientId, String idToken);

  record VerifiedIdentity(String email, String displayName) {}
}
