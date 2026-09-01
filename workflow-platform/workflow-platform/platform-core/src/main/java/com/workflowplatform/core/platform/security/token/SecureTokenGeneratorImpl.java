package com.workflowplatform.core.platform.security.token;

import java.security.SecureRandom;
import java.util.Base64;

public class SecureTokenGeneratorImpl implements SecureTokenGenerator {
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generateToken(int byteLength) {
        byte[] bytes = new byte[Math.max(16, byteLength)];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
