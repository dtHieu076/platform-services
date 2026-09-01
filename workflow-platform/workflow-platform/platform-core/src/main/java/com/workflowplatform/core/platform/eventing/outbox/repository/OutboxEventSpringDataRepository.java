package com.workflowplatform.core.platform.eventing.outbox.repository;

import com.workflowplatform.core.platform.eventing.outbox.entity.OutboxEventJpaEntity;
import com.workflowplatform.core.platform.eventing.outbox.entity.OutboxStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface OutboxEventSpringDataRepository extends JpaRepository<OutboxEventJpaEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<OutboxEventJpaEntity> findByStatusOrderByOccurredAtAscEventIdAsc(
            OutboxStatus status,
            Pageable pageable);
}
