package com.workflowplatform.core.identityaccess.user.repository;

import com.workflowplatform.core.identityaccess.user.entity.PasswordHistoryEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordHistoryRepository extends JpaRepository<PasswordHistoryEntity, UUID> {

  @Query(
      "SELECT e.passwordHash FROM PasswordHistoryEntity e "
          + "WHERE e.userId = :userId ORDER BY e.createdAt DESC")
  List<String> findRecentHashes(@Param("userId") UUID userId, Pageable pageable);

  @Query(
      "SELECT e.id FROM PasswordHistoryEntity e "
          + "WHERE e.userId = :userId ORDER BY e.createdAt DESC")
  List<UUID> findIdsDesc(@Param("userId") UUID userId);

  @Modifying
  @Query(
      "DELETE FROM PasswordHistoryEntity e " + "WHERE e.userId = :userId AND e.id NOT IN :keepIds")
  void deleteByUserIdAndIdNotIn(@Param("userId") UUID userId, @Param("keepIds") List<UUID> keepIds);
}
