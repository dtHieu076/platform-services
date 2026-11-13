package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.incident.entity.ApprovalTokenEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalTokenRepository extends JpaRepository<ApprovalTokenEntity, UUID> {

  Optional<ApprovalTokenEntity> findByTokenHash(String tokenHash);
}
