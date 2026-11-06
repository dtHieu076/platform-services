package com.workflowplatform.core.selfhealing.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.ApprovalTokenEntity;

public interface ApprovalTokenRepository extends JpaRepository<ApprovalTokenEntity, UUID> {

  Optional<ApprovalTokenEntity> findByTokenHash(String tokenHash);
}
