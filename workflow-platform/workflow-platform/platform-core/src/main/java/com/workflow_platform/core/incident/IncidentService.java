package com.workflow_platform.core.incident;

import com.workflow_platform.core.incident.dto.*;
import com.workflow_platform.core.job.dto.BackgroundJobResponse;
import java.util.List;
import java.util.UUID;

public interface IncidentService {
    List<IncidentResponse> listIncidents(String status, UUID processDefinitionId, UUID topicId, String incidentType, String createdAfter, String createdBefore, String sortBy, String sortDir, int page, int pageSize);
    IncidentDetailResponse getIncidentById(UUID id);
    Object retryIncident(UUID id, String note);
    BackgroundJobResponse bulkRetryIncidents(BulkRetryIncidentRequest request);
    IncidentDetailResponse resolveIncident(UUID id, ResolveIncidentRequest request);
}