package com.workflowplatform.core.selfhealing.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.ChangeEventEntity;
import com.workflowplatform.core.selfhealing.domain.enums.ChangeEventType;

public interface ChangeEventRepository extends JpaRepository<ChangeEventEntity, UUID> {

  List<ChangeEventEntity> findByEventTypeAndChangedAtAfterOrderByChangedAtAsc(
      ChangeEventType eventType, Instant after);

  List<ChangeEventEntity> findByTargetTypeAndTargetIdAndChangedAtAfterOrderByChangedAtAsc(
      String targetType, String targetId, Instant after);

  List<ChangeEventEntity> findByChangedAtBetweenOrderByChangedAtAsc(Instant from, Instant to);
}
