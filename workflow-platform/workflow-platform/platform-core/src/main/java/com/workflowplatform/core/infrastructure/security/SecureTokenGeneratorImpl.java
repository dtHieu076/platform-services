package com.workflowplatform.core.infrastructure.security;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Default implementation of {@link SecureTokenGenerator} backed by
 * {@link SecureRandom} and an alphanumeric alphabet.
 */
@Component
public class SecureTokenGeneratorImpl implements SecureTokenGenerator {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generateRandomToken(int length) {
        // Step 1: allocate the output buffer
        StringBuilder builder = new StringBuilder(length);
        // Step 2: pick random alphabet characters using a CSPRNG
        for (int i = 0; i < length; i++) {
            builder.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        return builder.toString();
    }
}
