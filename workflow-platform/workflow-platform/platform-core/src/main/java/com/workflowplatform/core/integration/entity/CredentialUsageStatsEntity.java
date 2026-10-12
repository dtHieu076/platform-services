package com.workflowplatform.core.integration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "credential_usage_stats",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_credential_usage_stats",
            columnNames = {"credential_id", "usage_date"}))
@Getter
@Setter
@NoArgsConstructor
public class CredentialUsageStatsEntity {

  @Id private UUID id;

  @Column(name = "credential_id", nullable = false)
  private UUID credentialId;

  @Column(name = "usage_date", nullable = false)
  private LocalDate usageDate;

  @Column(name = "use_count", nullable = false)
  private long useCount;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static CredentialUsageStatsEntity createNew(
      UUID credentialId, LocalDate date, Instant now) {
    Objects.requireNonNull(credentialId, "credentialId");
    Objects.requireNonNull(date, "date");
    Objects.requireNonNull(now, "now");

    CredentialUsageStatsEntity entity = new CredentialUsageStatsEntity();
    entity.setId(UUID.randomUUID());
    entity.setCredentialId(credentialId);
    entity.setUsageDate(date);
    entity.setUseCount(0L);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    return entity;
  }
}
