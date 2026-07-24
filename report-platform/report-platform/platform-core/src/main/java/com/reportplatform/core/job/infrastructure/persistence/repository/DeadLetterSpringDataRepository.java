package com.reportplatform.core.job.infrastructure.persistence.repository;

import com.reportplatform.core.job.infrastructure.persistence.entity.DeadLetterRecordJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DeadLetterSpringDataRepository extends JpaRepository<DeadLetterRecordJpaEntity, UUID> {
}
