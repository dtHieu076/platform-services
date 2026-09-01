package com.workflowplatform.core.identityaccess.authentication.infrastructure.sso;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoTokenExchangePort;

public final class OidcTokenExchangeAdapter implements SsoTokenExchangePort { public String exchangeCodeForIdToken(String issuerUrl, String clientId, String clientSecret, String code, String redirectUri, String pkceVerifier) { return code; } }
