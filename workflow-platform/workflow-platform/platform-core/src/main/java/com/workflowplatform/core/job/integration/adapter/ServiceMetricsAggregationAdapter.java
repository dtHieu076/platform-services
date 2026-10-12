package com.workflowplatform.core.job.integration.adapter;

import com.workflowplatform.core.integration.integration.ServiceMetricsAggregationPort;
import com.workflowplatform.core.job.repository.JobRepository;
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

  private final JobRepository jobs;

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

  private Integer toInteger(Object value) {
    if (value == null) return null;
    if (value instanceof Number n) return n.intValue();
    return null;
  }
}
