package com.workflowplatform.core.integration.integration.adapter;

import com.workflowplatform.core.integration.entity.SecretBlobEntity;
import com.workflowplatform.core.integration.integration.port.ServiceSecurityPort;
import com.workflowplatform.core.integration.repository.SecretBlobRepository;
import com.workflowplatform.core.platform.security.crypto.EncryptionService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ServiceSecurityAdapter implements ServiceSecurityPort {

    private static final int SECRET_BYTES = 32;
    private static final int PREFIX_LENGTH = 12;
    private static final String KEY_PREFIX = "wfp_";

    private final SecureRandom random = new SecureRandom();
    private final SecretBlobRepository repository;
    private final EncryptionService encryptionService;

    public ServiceSecurityAdapter(
            SecretBlobRepository repository, EncryptionService encryptionService) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.encryptionService = Objects.requireNonNull(encryptionService, "encryptionService");
    }

    @Override
    public String generateRawSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        random.nextBytes(bytes);
        return KEY_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    public String prefix(String rawSecret) {
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalArgumentException("API_KEY_REQUIRED");
        }
        String normalized = rawSecret.trim();
        return normalized.substring(0, Math.min(normalized.length(), PREFIX_LENGTH));
    }

    @Override
    public String hash(String rawSecret) {
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalArgumentException("API_KEY_REQUIRED");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawSecret.trim().getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashed);
        } catch (Exception exception) {
            throw new IllegalStateException("API_KEY_HASH_FAILED", exception);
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
        byte[] actual = hash(rawSecret).getBytes(StandardCharsets.UTF_8);
        byte[] expected = expectedHash.trim().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(actual, expected);
    }

    @Override
    public String store(String rawSecret) {
        Objects.requireNonNull(rawSecret, "rawSecret");
        if (rawSecret.isBlank()) {
            throw new IllegalArgumentException("SECRET_REQUIRED");
        }
        String reference = UUID.randomUUID().toString();
        String encrypted = encryptionService.encrypt(rawSecret);
        repository.save(SecretBlobEntity.create(reference, encrypted));
        return reference;
    }

    @Override
    public boolean verify(String rawSecret, String reference) {
        if (rawSecret == null || rawSecret.isBlank())
            return false;
        if (reference == null || reference.isBlank())
            return false;

        Optional<SecretBlobEntity> blob = repository.findById(reference.trim());
        if (blob.isEmpty())
            return false;

        String stored = encryptionService.decrypt(blob.get().getEncryptedBlob());
        return MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8), rawSecret.getBytes(StandardCharsets.UTF_8));
    }
}