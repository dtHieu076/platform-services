package com.workflowplatform.core.infrastructure.security;

/**
 * Generates cryptographically secure random tokens used for API keys and
 * OAuth2 client secrets (UC-34). Centralized so every caller uses the same
 * source of randomness and character set.
 */
public interface SecureTokenGenerator {

    /** Generates a random alphanumeric string of the given length. */
    String generateRandomToken(int length);
}
