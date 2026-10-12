package com.workflowplatform.core.integration.service.impl;

import com.workflowplatform.core.integration.dto.response.ServiceMetricsResponse;
import com.workflowplatform.core.integration.repository.ServiceMetricsDailyRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.integration.service.ServiceMetricsService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceMetricsServiceImpl implements ServiceMetricsService {

  private static final int MAX_DAYS = 366;

  private final ServiceRepository services;
  private final ServiceMetricsDailyRepository metrics;

  @Override
  public List<ServiceMetricsResponse> list(UUID environmentId, UUID serviceId, int days) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");

    services
        .findByIdAndEnvironmentId(serviceId, environmentId)
        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

    int safeDays = days <= 0 ? 7 : Math.min(days, MAX_DAYS);
    LocalDate since = LocalDate.now(ZoneOffset.UTC).minusDays(safeDays);

    return metrics
        .findByServiceIdAndMetricDateGreaterThanEqualOrderByMetricDateAsc(serviceId, since)
        .stream()
        .map(ServiceMetricsResponse::fromEntity)
        .toList();
  }
}
