package com.workflowplatform.core.incident.service;

import com.workflowplatform.core.incident.dto.request.BulkRetryIncidentRequest;
import com.workflowplatform.core.incident.dto.request.ResolveIncidentRequest;
import com.workflowplatform.core.incident.dto.request.RetryIncidentRequest;
import com.workflowplatform.core.incident.dto.response.BulkRetryIncidentResponse;
import com.workflowplatform.core.incident.dto.response.ResolveIncidentResponse;
import com.workflowplatform.core.incident.dto.response.RetryIncidentResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IncidentCommandService {

  RetryIncidentResponse retry(
      UUID environmentId, UUID incidentId, RetryIncidentRequest request, UUID actorId);

  ResolveIncidentResponse resolve(
      UUID environmentId, UUID incidentId, ResolveIncidentRequest request, UUID actorId);

  BulkRetryIncidentResponse bulkRetry(
      UUID environmentId, BulkRetryIncidentRequest request, UUID actorId);

  /**
   * Worker method — được gọi từ BackgroundJob worker. Payload là Map tự do từ background job
   * record.
   */
  void executeBackgroundBulkRetry(
      UUID environmentId, Map<String, Object> filters, List<UUID> scopeTeamIds);
}
