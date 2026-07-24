package com.workflowplatform.core.infrastructure.security;

/**
 * Two-way symmetric encryption for secrets that must be readable again by
 * the platform itself (e.g. webhook_subscriptions.secret_encrypted, used to
 * sign outbound HMAC payloads — see DB spec section 3.10 technical debt note).
 * Not to be confused with one-way password hashing (see PasswordEncoder).
 */
public interface EncryptionService {

    /** Encrypts plain text, returning a Base64-encoded ciphertext string. */
    String encrypt(String plainText);

    /** Decrypts a Base64-encoded ciphertext string produced by {@link #encrypt}. */
    String decrypt(String cipherText);
}
