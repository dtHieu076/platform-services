package com.workflowplatform.core.integration.infrastructure.secretstore;

import com.workflowplatform.core.integration.application.port.out.SecretStorePort;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.SecretBlobJpaEntity;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.SecretBlobSpringDataRepository;
import com.workflowplatform.core.platform.security.crypto.EncryptionService;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class LocalSecretStoreAdapter implements SecretStorePort {

  private final SecretBlobSpringDataRepository repository;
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

    repository.save(new SecretBlobJpaEntity(reference, encrypted, clock.now()));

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

    Optional<SecretBlobJpaEntity> blob = repository.findById(reference.trim());
    if (blob.isEmpty()) {
      return false;
    }

    String stored = encryptionService.decrypt(blob.get().getEncryptedBlob());

    return MessageDigest.isEqual(
        stored.getBytes(StandardCharsets.UTF_8), rawSecret.getBytes(StandardCharsets.UTF_8));
  }
}
