package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.SsoIdTokenVerifierPort;
import org.springframework.stereotype.Component;

/**
 * Placeholder — cần verify signature, audience, issuer, nonce với IdP.
 */
@Component
public class OidcIdTokenVerifierAdapter implements SsoIdTokenVerifierPort {

  @Override
  public VerifiedIdentity verify(String issuerUrl, String clientId, String idToken) {
    return new VerifiedIdentity("sso-user@example.com", "SSO User");
  }
}
