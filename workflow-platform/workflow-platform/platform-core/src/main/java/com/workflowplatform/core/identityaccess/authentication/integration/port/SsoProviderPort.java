package com.workflowplatform.core.identityaccess.authentication.integration.port;

import java.util.UUID;

public interface SsoProviderPort {

    DiscoveryResult testDiscovery(String issuerUrl);

    String exchangeCodeForIdToken(
            String issuerUrl,
            String clientId,
            String clientSecret,
            String code,
            String redirectUri,
            String pkceVerifier);

    VerifiedIdentity verifyIdToken(String issuerUrl, String clientId, String idToken);

    UUID findOrCreateSsoUser(String email, String displayName);

    PkcePair generatePkce();

    record DiscoveryResult(boolean success, String message, long latencyMs) {
    }

    record VerifiedIdentity(String email, String displayName) {
    }

    record PkcePair(String verifier, String challenge) {
    }
}