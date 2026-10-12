package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.dto.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.dto.response.ServiceDetailResponse;
import com.workflowplatform.core.integration.dto.response.ServiceResponse;
import java.util.UUID;

public interface ServiceCommandService {

  ServiceResponse register(
      UUID environmentId,
      RegisterServiceRequest request,
      UUID actorId,
      String ipAddress,
      String userAgent);

  ServiceDetailResponse update(
      UUID environmentId, UUID serviceId, UpdateServiceRequest request, UUID actorId);

  ServiceDetailResponse activate(UUID environmentId, UUID serviceId, String reason, UUID actorId);

  ServiceDetailResponse deactivate(UUID environmentId, UUID serviceId, String reason, UUID actorId);

  void delete(UUID environmentId, UUID serviceId, String reason, UUID actorId);
}
