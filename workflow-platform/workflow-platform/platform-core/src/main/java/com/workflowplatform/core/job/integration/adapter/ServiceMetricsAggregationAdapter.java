package com.workflowplatform.core.job.integration.adapter;

import com.workflowplatform.core.integration.integration.port.ServiceMetricsAggregationPort;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceMetricsAggregationAdapter implements ServiceMetricsAggregationPort {

   private final JobProjectionRepository jobs;

  @Override
  public List<ServiceMetricsAggregation> aggregateByService(Instant from, Instant to) {
    if (from == null || to == null || !from.isBefore(to)) return List.of();

    List<Object[]> rows = jobs.aggregateServiceMetrics(from, to);
    List<ServiceMetricsAggregation> result = new ArrayList<>(rows.size());

    for (Object[] row : rows) {
      if (row == null || row.length < 8) continue;
      try {
        result.add(
            new ServiceMetricsAggregation(
                (UUID) row[0],
                ((Number) row[1]).longValue(),
                ((Number) row[2]).longValue(),
                ((Number) row[3]).longValue(),
                toInteger(row[4]),
                toInteger(row[5]),
                toInteger(row[6]),
                toInteger(row[7])));
      } catch (RuntimeException ex) {
        log.warn("service_metrics_row_skipped error={}", ex.getMessage());
      }
    }
    return result;
  }

  @Override
  public ServiceMetricsAggregation aggregateForService(UUID serviceId, Instant from, Instant to) {
    if (serviceId == null || from == null || to == null || !from.isBefore(to)) {
      return null;
    }

    List<Object[]> rows = jobs.aggregateServiceMetricsForService(serviceId, from, to);
    if (rows.isEmpty()) return null;

    Object[] row = rows.get(0);
    if (row == null || row.length < 8) return null;

    return new ServiceMetricsAggregation(
        serviceId,
        ((Number) row[0]).longValue(),
        ((Number) row[1]).longValue(),
        ((Number) row[2]).longValue(),
        toInteger(row[3]),
        toInteger(row[4]),
        toInteger(row[5]),
        toInteger(row[6]));
  }

  private Integer toInteger(Object value) {
    if (value == null) return null;
    if (value instanceof Number n) return n.intValue();
    return null;
  }
}
