package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.LoginFailureJpaEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoginFailureSpringDataRepository extends JpaRepository<LoginFailureJpaEntity, UUID> {

    Optional<LoginFailureJpaEntity> findByEmail(String email);

    void deleteByEmail(String email);

    @Modifying
    @Query("DELETE FROM LoginFailureJpaEntity f WHERE f.lockedUntil IS NOT NULL AND f.lockedUntil <= :now")
    int deleteExpiredLocks(@Param("now") Instant now);
}