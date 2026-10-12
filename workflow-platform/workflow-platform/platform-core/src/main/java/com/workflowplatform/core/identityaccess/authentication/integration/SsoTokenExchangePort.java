package com.workflowplatform.core.identityaccess.authentication.integration;

public interface SsoTokenExchangePort {

  String exchangeCodeForIdToken(
      String issuerUrl,
      String clientId,
      String clientSecret,
      String code,
      String redirectUri,
      String pkceVerifier);
}
