package com.workflowplatform.core.dashboard.integration.adapter;

import com.workflowplatform.core.dashboard.integration.DashboardJobMetricsPort;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaDashboardJobMetricsAdapter implements DashboardJobMetricsPort {

  @Override
  public BigDecimal jobThroughputPerMinute(UUID environmentId) {
    // Code cũ giữ nguyên — placeholder trả ZERO
    return BigDecimal.ZERO;
  }
}
