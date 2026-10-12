package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.CredentialUsageStatsEntity;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CredentialUsageStatsRepository
    extends JpaRepository<CredentialUsageStatsEntity, UUID> {

  @Query(
      "SELECT COALESCE(SUM(s.useCount), 0L) FROM CredentialUsageStatsEntity s "
          + "WHERE s.credentialId = :credentialId AND s.usageDate >= :since")
  long sumUseCountSince(@Param("credentialId") UUID credentialId, @Param("since") LocalDate since);

  /** Atomic upsert increment — an toàn khi nhiều instance flush đồng thời. */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO credential_usage_stats
              (id, credential_id, usage_date, use_count, created_at, updated_at)
          VALUES (:id, :credentialId, :date, :delta, :now, :now)
          ON CONFLICT (credential_id, usage_date)
          DO UPDATE SET
              use_count = credential_usage_stats.use_count + EXCLUDED.use_count,
              updated_at = EXCLUDED.updated_at
          """,
      nativeQuery = true)
  void upsertIncrement(
      @Param("id") UUID id,
      @Param("credentialId") UUID credentialId,
      @Param("date") LocalDate date,
      @Param("delta") long delta,
      @Param("now") Instant now);
}
