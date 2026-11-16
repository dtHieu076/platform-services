package com.workflowplatform.core.identityaccess.authentication.repository;

import com.workflowplatform.core.identityaccess.authentication.entity.RefreshTokenSessionEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenSessionRepository
    extends JpaRepository<RefreshTokenSessionEntity, UUID> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select r from RefreshTokenSessionEntity r where r.tokenHash = :hash")
  Optional<RefreshTokenSessionEntity> findByTokenHashForUpdate(@Param("hash") String hash);

  @Modifying
  @Query(
      "update RefreshTokenSessionEntity r set r.revokedAt = :at, r.revocationReason = :reason "
          + "where r.familyId = :family and r.revokedAt is null")
  int revokeFamily(
      @Param("family") UUID family, @Param("at") Instant at, @Param("reason") String reason);

  @Modifying
  @Query(
      "update RefreshTokenSessionEntity r set r.revokedAt = :at, r.revocationReason = :reason "
          + "where r.userId = :userId and r.revokedAt is null")
  int revokeAllByUserId(
      @Param("userId") UUID userId, @Param("at") Instant at, @Param("reason") String reason);

  @Modifying
  @Query(
      "update RefreshTokenSessionEntity r set r.revokedAt = :at, r.revocationReason = :reason "
          + "where r.organizationId = :organizationId and r.revokedAt is null")
  int revokeAllByOrganizationId(
      @Param("organizationId") UUID organizationId,
      @Param("at") Instant at,
      @Param("reason") String reason);

  @Modifying
  @Query("delete from RefreshTokenSessionEntity r where r.absoluteExpiresAt <= :now")
  int deleteExpired(@Param("now") Instant now);
}
