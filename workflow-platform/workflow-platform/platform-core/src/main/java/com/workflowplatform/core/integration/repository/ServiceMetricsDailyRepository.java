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

  /**
   * Truy vấn range [fromDate, toDate] (inclusive cả 2 đầu) — phục vụ granularity=day/week/month.
   * Sort ASC để frontend render chart theo thứ tự thời gian.
   */
  List<ServiceMetricsDailyEntity> findByServiceIdAndMetricDateBetweenOrderByMetricDateAsc(
      UUID serviceId, LocalDate fromDate, LocalDate toDate);

  /** Lấy ngày mới nhất có metrics của service — dùng để tính "gần nhất có dữ liệu". */
  Optional<ServiceMetricsDailyEntity> findTopByServiceIdOrderByMetricDateDesc(UUID serviceId);
}
