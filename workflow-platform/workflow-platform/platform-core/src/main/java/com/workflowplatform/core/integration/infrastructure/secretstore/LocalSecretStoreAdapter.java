package com.workflowplatform.core.integration.infrastructure.secretstore;

import com.workflowplatform.core.integration.application.port.out.SecretStorePort;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.SecretBlobJpaEntity;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.SecretBlobSpringDataRepository;
import com.workflowplatform.core.platform.security.crypto.EncryptionService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Local Secret Store Adapter — implementation mặc định self-contained (BR-055).
 *
 * <p>Secret material được mã hóa qua {@link EncryptionService} và lưu blob trong bảng riêng.
 * Reference là UUID opaque, không tiết lộ thông tin về secret.
 *
 * <p><b>Lưu ý production:</b> {@code EncryptionServiceImpl} hiện tại chỉ dùng Base64. Đây là điểm
 * cần nâng cấp (AES-GCM hoặc envelope encryption) trước khi vận hành production.
 */
public final class LocalSecretStoreAdapter implements SecretStorePort {

  private final SecretBlobSpringDataRepository repository;
  private final EncryptionService encryptionService;
  private final Clock clock;

  public LocalSecretStoreAdapter(
      SecretBlobSpringDataRepository repository, EncryptionService encryptionService, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.encryptionService = Objects.requireNonNull(encryptionService, "encryptionService");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public String store(String rawSecret) {
    Objects.requireNonNull(rawSecret, "rawSecret");
    if (rawSecret.isBlank()) {
      throw new IllegalArgumentException("SECRET_REQUIRED");
    }

    String reference = UUID.randomUUID().toString();
    String encrypted = encryptionService.encrypt(rawSecret);

    repository.save(new SecretBlobJpaEntity(reference, encrypted, clock.instant()));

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
