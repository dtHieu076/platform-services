package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.RevokedTokenJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface RevokedTokenSpringDataRepository extends JpaRepository<RevokedTokenJpaEntity, UUID> {

    boolean existsByTokenHash(String tokenHash);

    @Modifying
    @Query("DELETE FROM RevokedTokenJpaEntity r WHERE r.expiryAt <= :now")
    int deleteByExpiryAtBefore(@Param("now") Instant now);
}