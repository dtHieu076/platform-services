package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.SsoTokenExchangePort;
import org.springframework.stereotype.Component;

/**
 * Placeholder — cần POST tới {@code /token} endpoint của IdP với code + PKCE verifier.
 */
@Component
public class OidcTokenExchangeAdapter implements SsoTokenExchangePort {

  @Override
  public String exchangeCodeForIdToken(
      String issuerUrl,
      String clientId,
      String clientSecret,
      String code,
      String redirectUri,
      String pkceVerifier) {
    return code;
  }
}
