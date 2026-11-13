package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnFindingEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BpmnFindingRepository extends JpaRepository<BpmnFindingEntity, UUID> {

  List<BpmnFindingEntity> findByReviewIdOrderByPriorityAscCreatedAtAsc(UUID reviewId);

  Optional<BpmnFindingEntity> findByIdAndReviewId(UUID id, UUID reviewId);
}
