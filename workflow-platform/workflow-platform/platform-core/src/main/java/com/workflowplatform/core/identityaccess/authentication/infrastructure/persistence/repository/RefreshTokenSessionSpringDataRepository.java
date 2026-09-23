package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.RefreshTokenSessionJpaEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenSessionSpringDataRepository extends JpaRepository<RefreshTokenSessionJpaEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RefreshTokenSessionJpaEntity r where r.tokenHash=:hash")
    Optional<RefreshTokenSessionJpaEntity> findByTokenHashForUpdate(@Param("hash") String hash);
    @Modifying @Query("update RefreshTokenSessionJpaEntity r set r.revokedAt=:at,r.revocationReason=:reason where r.familyId=:family and r.revokedAt is null")
    int revokeFamily(@Param("family") UUID family, @Param("at") Instant at, @Param("reason") String reason);
    @Modifying @Query("update RefreshTokenSessionJpaEntity r set r.revokedAt=:at,r.revocationReason=:reason where r.userId=:userId and r.revokedAt is null")
    int revokeAllByUserId(@Param("userId") UUID userId, @Param("at") Instant at, @Param("reason") String reason);
    @Modifying @Query("delete from RefreshTokenSessionJpaEntity r where r.absoluteExpiresAt<=:now")
    int deleteExpired(@Param("now") Instant now);
}
