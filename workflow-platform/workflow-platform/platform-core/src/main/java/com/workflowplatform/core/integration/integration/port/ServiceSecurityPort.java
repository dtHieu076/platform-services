package com.workflowplatform.core.integration.integration.port;

public interface ServiceSecurityPort {

    // --- API key generation / hashing ---
    String generateRawSecret();

    String prefix(String rawSecret);

    String hash(String rawSecret);

    boolean matches(String rawSecret, String expectedHash);

    // --- Secret material storage ---
    String store(String rawSecret);

    boolean verify(String rawSecret, String reference);
}