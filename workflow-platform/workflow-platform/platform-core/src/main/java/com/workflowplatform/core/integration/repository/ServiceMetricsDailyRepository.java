package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.ServiceMetricsDailyEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceMetricsDailyRepository
    extends JpaRepository<ServiceMetricsDailyEntity, UUID> {

  Optional<ServiceMetricsDailyEntity> findByServiceIdAndMetricDate(
      UUID serviceId, LocalDate metricDate);

  List<ServiceMetricsDailyEntity> findByServiceIdAndMetricDateGreaterThanEqualOrderByMetricDateAsc(
      UUID serviceId, LocalDate since);
}
