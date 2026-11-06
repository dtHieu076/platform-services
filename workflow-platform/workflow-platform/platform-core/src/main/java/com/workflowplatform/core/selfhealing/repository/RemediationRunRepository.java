package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.entity.RemediationRunEntity;
import com.workflowplatform.core.selfhealing.domain.enums.RemediationStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RemediationRunRepository
        extends JpaRepository<RemediationRunEntity, UUID>,
        JpaSpecificationExecutor<RemediationRunEntity> {

    List<RemediationRunEntity> findByFailureIdOrderByCreatedAtDesc(UUID failureId);

    List<RemediationRunEntity> findBySessionIdOrderByCreatedAtDesc(UUID sessionId);

    Optional<RemediationRunEntity> findFirstByFailureIdAndStatusInOrderByCreatedAtDesc(
            UUID failureId, Collection<RemediationStatus> statuses);

    List<RemediationRunEntity> findByStatusIn(Collection<RemediationStatus> statuses);

    Optional<RemediationRunEntity> findByIdempotencyKey(String idempotencyKey);
}