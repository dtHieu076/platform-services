package com.workflowplatform.core.identityaccess.authentication.repository;

import com.workflowplatform.core.identityaccess.authentication.entity.RevokedTokenEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RevokedTokenRepository extends JpaRepository<RevokedTokenEntity, UUID> {

    boolean existsByTokenHash(String tokenHash);

    @Modifying
    @Query("DELETE FROM RevokedTokenEntity r WHERE r.expiryAt <= :now")
    int deleteByExpiryAtBefore(@Param("now") Instant now);
}