package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.response.ServiceMetricsResponse;
import java.util.List;
import java.util.UUID;

public interface ServiceMetricsService {

  List<ServiceMetricsResponse> list(UUID environmentId, UUID serviceId, int days);
}
