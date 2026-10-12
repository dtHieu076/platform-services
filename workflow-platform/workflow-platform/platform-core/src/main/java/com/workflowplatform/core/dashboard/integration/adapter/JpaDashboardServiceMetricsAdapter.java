package com.workflowplatform.core.dashboard.integration.adapter;

import com.workflowplatform.core.dashboard.dto.response.ServicePerformanceResponse;
import com.workflowplatform.core.dashboard.integration.DashboardServiceMetricsPort;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaDashboardServiceMetricsAdapter implements DashboardServiceMetricsPort {

  @Override
  public long countOnlineServices(UUID environmentId) {
    // Code cũ giữ nguyên — placeholder
    return 0L;
  }

  @Override
  public long countOfflineServices(UUID environmentId) {
    // Code cũ giữ nguyên — placeholder
    return 0L;
  }

  @Override
  public List<ServicePerformanceResponse> servicePerformance(
      UUID environmentId, Instant from, Instant to) {
    // Code cũ giữ nguyên — placeholder
    return List.of();
  }
}
