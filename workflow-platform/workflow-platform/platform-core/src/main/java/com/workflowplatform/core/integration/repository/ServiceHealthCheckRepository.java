package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.ServiceHealthCheckEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceHealthCheckRepository
    extends JpaRepository<ServiceHealthCheckEntity, UUID> {

  List<ServiceHealthCheckEntity> findByServiceIdOrderByCheckedAtDesc(
      UUID serviceId, Pageable pageable);
}
