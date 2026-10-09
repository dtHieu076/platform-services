package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "service_credential_secret_blobs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecretBlobJpaEntity {

  @Id
  @Column(name = "reference", nullable = false, updatable = false, length = 64)
  private String reference;

  @Column(name = "encrypted_blob", nullable = false, columnDefinition = "TEXT")
  private String encryptedBlob;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
