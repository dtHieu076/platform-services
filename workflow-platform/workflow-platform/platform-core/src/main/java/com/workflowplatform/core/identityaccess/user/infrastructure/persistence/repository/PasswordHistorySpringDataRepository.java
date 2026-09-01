package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.PasswordHistoryJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordHistorySpringDataRepository extends JpaRepository<PasswordHistoryJpaEntity, UUID> {

    @Query("SELECT e.passwordHash FROM PasswordHistoryJpaEntity e WHERE e.userId = :userId ORDER BY e.createdAt DESC")
    List<String> findRecentHashesByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Query("SELECT e.id FROM PasswordHistoryJpaEntity e WHERE e.userId = :userId ORDER BY e.createdAt DESC")
    List<UUID> findIdsByUserIdOrderByCreatedAtDesc(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM PasswordHistoryJpaEntity e WHERE e.userId = :userId AND e.id NOT IN :keepIds")
    void deleteByUserIdAndIdNotIn(@Param("userId") UUID userId, @Param("keepIds") List<UUID> keepIds);

    @Modifying
    @Query("DELETE FROM PasswordHistoryJpaEntity e WHERE e.userId = :userId")
    void deleteByUserId(@Param("userId") UUID userId);
}
