package com.workflowplatform.core.integration.infrastructure.security.apikey;

import com.workflowplatform.core.integration.application.port.out.ApiKeyHashPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class ApiKeyHashAdapter
        implements ApiKeyHashPort {

    private static final int SECRET_BYTES = 32;
    private static final int PREFIX_LENGTH = 12;
    private static final String KEY_PREFIX = "wfp_";

    private final SecureRandom random = new SecureRandom();

    @Override
    public String generateRawSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        random.nextBytes(bytes);

        return KEY_PREFIX
                + Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(bytes);
    }

    @Override
    public String prefix(String rawSecret) {
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalArgumentException(
                    "API_KEY_REQUIRED"
            );
        }

        String normalized = rawSecret.trim();

        return normalized.substring(
                0,
                Math.min(normalized.length(), PREFIX_LENGTH)
        );
    }

    @Override
    public String hash(String rawSecret) {
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalArgumentException(
                    "API_KEY_REQUIRED"
            );
        }

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashed = digest.digest(
                    rawSecret.trim()
                            .getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder()
                    .encodeToString(hashed);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "API_KEY_HASH_FAILED",
                    exception
            );
        }
    }

    @Override
    public boolean matches(String rawSecret, String expectedHash) {
        if (rawSecret == null
                || rawSecret.isBlank()
                || expectedHash == null
                || expectedHash.isBlank()) {
            return false;
        }

        byte[] actual = hash(rawSecret)
                .getBytes(StandardCharsets.UTF_8);

        byte[] expected = expectedHash.trim()
                .getBytes(StandardCharsets.UTF_8);

        return MessageDigest.isEqual(actual, expected);
    }
}