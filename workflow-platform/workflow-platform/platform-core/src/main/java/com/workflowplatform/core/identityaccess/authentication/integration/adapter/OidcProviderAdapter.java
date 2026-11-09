package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.port.SsoProviderPort;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Placeholder adapter cho OIDC SSO.
 *
 * <p>Khi implement thật, cần:
 * <ul>
 *   <li>testDiscovery: GET {issuerUrl}/.well-known/openid-configuration
 *   <li>exchangeCodeForIdToken: POST {issuerUrl}/token với code + PKCE verifier
 *   <li>verifyIdToken: verify signature, audience, issuer, nonce với JWKS của IdP
 *   <li>findOrCreateSsoUser: lookup user theo email, nếu chưa có thì tạo account SSO thuần
 *   <li>generatePkce: sinh code_verifier và S256 challenge
 * </ul>
 */
@Component
public class OidcProviderAdapter implements SsoProviderPort {

    private final SecureRandom random = new SecureRandom();

    @Override
    public DiscoveryResult testDiscovery(String issuerUrl) {
        return new DiscoveryResult(true, "OK", 0L);
    }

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

    @Override
    public VerifiedIdentity verifyIdToken(String issuerUrl, String clientId, String idToken) {
        return new VerifiedIdentity("sso-user@example.com", "SSO User");
    }

    @Override
    public UUID findOrCreateSsoUser(String email, String displayName) {
        return UUID.randomUUID();
    }

    @Override
    public PkcePair generatePkce() {
        byte[] bytes = new byte[48];
        random.nextBytes(bytes);
        String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new PkcePair(verifier, verifier);
    }
}