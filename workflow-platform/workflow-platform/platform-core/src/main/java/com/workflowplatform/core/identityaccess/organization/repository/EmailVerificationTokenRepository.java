package com.workflowplatform.core.identityaccess.organization.repository;

import com.workflowplatform.core.identityaccess.organization.entity.EmailVerificationTokenEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailVerificationTokenRepository
    extends JpaRepository<EmailVerificationTokenEntity, UUID> {

  Optional<EmailVerificationTokenEntity> findByTokenHash(String tokenHash);

  @Modifying
  @Query(
      "DELETE FROM EmailVerificationTokenEntity t "
          + "WHERE t.userId = :userId AND t.usedAt IS NULL")
  void deleteUnusedByUserId(@Param("userId") UUID userId);
}