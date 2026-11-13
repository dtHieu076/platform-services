package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.ChangeEventEntity;
import com.workflowplatform.core.selfhealing.domain.platform.enums.ChangeEventType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeEventRepository extends JpaRepository<ChangeEventEntity, UUID> {

  List<ChangeEventEntity> findByEventTypeAndChangedAtAfterOrderByChangedAtAsc(
      ChangeEventType eventType, Instant after);

  List<ChangeEventEntity> findByTargetTypeAndTargetIdAndChangedAtAfterOrderByChangedAtAsc(
      String targetType, String targetId, Instant after);

  List<ChangeEventEntity> findByChangedAtBetweenOrderByChangedAtAsc(Instant from, Instant to);

  List<ChangeEventEntity> findByEnvironmentIdAndChangedAtBetweenOrderByChangedAtAsc(
      UUID environmentId, Instant from, Instant to);
}
