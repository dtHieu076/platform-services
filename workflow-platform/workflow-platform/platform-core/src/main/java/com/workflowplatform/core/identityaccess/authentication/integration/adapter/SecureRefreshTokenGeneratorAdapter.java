package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.integration.port.RefreshTokenGeneratorPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SecureRefreshTokenGeneratorAdapter implements RefreshTokenGeneratorPort {

    private final SecureRandom random = new SecureRandom();
    private final AuthenticationSessionProperties properties;

    @Override
    public String generate() {
        byte[] value = new byte[properties.refreshTokenBytes()];
        random.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    @Override
    public String hash(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("REFRESH_TOKEN_REQUIRED");
        }
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("REFRESH_TOKEN_HASH_FAILED", e);
        }
    }
}