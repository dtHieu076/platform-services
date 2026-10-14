package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.ServiceMetricsHourlyEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServiceMetricsHourlyRepository
    extends JpaRepository<ServiceMetricsHourlyEntity, UUID> {

  Optional<ServiceMetricsHourlyEntity> findByServiceIdAndMetricHour(
      UUID serviceId, Instant metricHour);

  /**
   * Truy vấn range [from, to) — half-open để tránh trùng bucket khi chuyển range liên tiếp. Kết quả
   * sort ASC để frontend render chart theo thứ tự thời gian.
   */
  @Query(
      """
      SELECT e FROM ServiceMetricsHourlyEntity e
      WHERE e.serviceId = :serviceId
        AND e.metricHour >= :from
        AND e.metricHour < :to
      ORDER BY e.metricHour ASC
      """)
  List<ServiceMetricsHourlyEntity> findByServiceIdAndMetricHourBetween(
      @Param("serviceId") UUID serviceId, @Param("from") Instant from, @Param("to") Instant to);
}
