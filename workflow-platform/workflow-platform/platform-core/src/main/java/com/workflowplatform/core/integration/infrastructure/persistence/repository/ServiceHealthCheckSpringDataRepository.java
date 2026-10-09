package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceHealthCheckJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceHealthCheckSpringDataRepository
    extends JpaRepository<ServiceHealthCheckJpaEntity, UUID> {
  List<ServiceHealthCheckJpaEntity> findByServiceIdOrderByCheckedAtDesc(
      UUID serviceId, Pageable pageable);
}
