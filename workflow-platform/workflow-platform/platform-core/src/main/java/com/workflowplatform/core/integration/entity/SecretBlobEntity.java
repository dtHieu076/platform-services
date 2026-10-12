package com.workflowplatform.core.integration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "service_credential_secret_blobs")
@Getter
@Setter
@NoArgsConstructor
public class SecretBlobEntity {

  @Id
  @Column(name = "reference", nullable = false, updatable = false, length = 64)
  private String reference;

  @Column(name = "encrypted_blob", nullable = false, columnDefinition = "TEXT")
  private String encryptedBlob;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static SecretBlobEntity create(String reference, String encryptedBlob) {
    Objects.requireNonNull(reference, "reference");
    Objects.requireNonNull(encryptedBlob, "encryptedBlob");

    SecretBlobEntity entity = new SecretBlobEntity();
    entity.setReference(reference);
    entity.setEncryptedBlob(encryptedBlob);
    return entity;
  }
}
