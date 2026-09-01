package com.workflowplatform.core.identityaccess.authentication.application.port.out;

public interface SsoTokenExchangePort {
    String exchangeCodeForIdToken(String issuerUrl, String clientId, String clientSecret, String code, String redirectUri, String pkceVerifier);
}
