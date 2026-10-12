package com.workflowplatform.core.integration.integration.adapter;

import com.workflowplatform.core.integration.entity.SecretBlobEntity;
import com.workflowplatform.core.integration.integration.SecretStorePort;
import com.workflowplatform.core.integration.repository.SecretBlobRepository;
import com.workflowplatform.core.platform.security.crypto.EncryptionService;
import com.workflowplatform.core.shared.port.ClockPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LocalSecretStoreAdapter implements SecretStorePort {

  private final SecretBlobRepository repository;
  private final EncryptionService encryptionService;
  private final ClockPort clock;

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
    if (rawSecret == null || rawSecret.isBlank()) {
      return false;
    }
    if (reference == null || reference.isBlank()) {
      return false;
    }

    Optional<SecretBlobEntity> blob = repository.findById(reference.trim());
    if (blob.isEmpty()) {
      return false;
    }

    String stored = encryptionService.decrypt(blob.get().getEncryptedBlob());

    return MessageDigest.isEqual(
        stored.getBytes(StandardCharsets.UTF_8), rawSecret.getBytes(StandardCharsets.UTF_8));
  }
}
