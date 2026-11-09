package com.workflowplatform.core.identityaccess.authentication.repository;

import com.workflowplatform.core.identityaccess.authentication.entity.LoginFailureEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoginFailureRepository extends JpaRepository<LoginFailureEntity, UUID> {

    Optional<LoginFailureEntity> findByEmail(String email);

    void deleteByEmail(String email);

    @Modifying
    @Query("DELETE FROM LoginFailureEntity f "
            + "WHERE f.lockedUntil IS NOT NULL AND f.lockedUntil <= :now")
    int deleteExpiredLocks(@Param("now") Instant now);
}