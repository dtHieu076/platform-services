package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * JPA entity lưu blob secret đã mã hóa của Local Secret Store Adapter. Bảng tách biệt khỏi
 * service_credentials để secret không bao giờ xuất hiện trong các truy vấn metadata credential.
 */
@Entity
@Table(name = "service_credential_secret_blobs")
@Getter
@Setter
@NoArgsConstructor
public class SecretBlobJpaEntity {

  @Id
  @Column(name = "reference", nullable = false, updatable = false, length = 64)
  private String reference;

  @Column(name = "encrypted_blob", nullable = false, columnDefinition = "TEXT")
  private String encryptedBlob;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public SecretBlobJpaEntity(String reference, String encryptedBlob, Instant createdAt) {
    this.reference = reference;
    this.encryptedBlob = encryptedBlob;
    this.createdAt = createdAt;
  }
}
