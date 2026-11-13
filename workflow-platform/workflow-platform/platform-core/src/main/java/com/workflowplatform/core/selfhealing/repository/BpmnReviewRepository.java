package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnReviewEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewStatus;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewTrigger;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BpmnReviewRepository extends JpaRepository<BpmnReviewEntity, UUID> {

  List<BpmnReviewEntity> findTop5ByStatusOrderByCreatedAtAsc(BpmnReviewStatus status);

  Optional<BpmnReviewEntity>
      findFirstByProcessDefinitionVersionIdAndCompletedAtIsNullOrderByCreatedAtDesc(
          UUID processDefinitionVersionId);

  boolean existsByProcessDefinitionVersionIdAndCompletedAtIsNull(UUID processDefinitionVersionId);

  List<BpmnReviewEntity> findByProcessDefinitionVersionIdOrderByCreatedAtDesc(
      UUID processDefinitionVersionId);

  List<BpmnReviewEntity> findByEnvironmentIdAndProcessDefinitionVersionIdOrderByCreatedAtDesc(
      UUID environmentId, UUID processDefinitionVersionId);

  Optional<BpmnReviewEntity>
      findFirstByEnvironmentIdAndRawBpmnHashAndTriggerInAndCreatedAtAfterOrderByCreatedAtDesc(
          UUID environmentId,
          String rawBpmnHash,
          Collection<BpmnReviewTrigger> triggers,
          Instant createdAfter);

  List<BpmnReviewEntity> findByEnvironmentIdAndTriggerInOrderByCreatedAtDesc(
      UUID environmentId, Collection<BpmnReviewTrigger> triggers, Pageable pageable);

  boolean existsByProcessDefinitionVersionIdAndTriggerAndStatusIn(
      UUID processDefinitionVersionId,
      BpmnReviewTrigger trigger,
      Collection<BpmnReviewStatus> statuses);

  long countByProcessDefinitionVersionIdAndTrigger(
      UUID processDefinitionVersionId, BpmnReviewTrigger trigger);
}
