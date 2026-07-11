package com.yourplatform.core.incident;

import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.incident.dto.BulkRetryIncidentRequest;
import com.yourplatform.core.incident.dto.IncidentDetailResponse;
import com.yourplatform.core.incident.dto.IncidentListItemResponse;
import com.yourplatform.core.incident.dto.ResolveIncidentRequest;
import com.yourplatform.core.incident.dto.RetryIncidentRequest;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IncidentService {

    PageResponse<IncidentListItemResponse> list(
            String environment, Integer page, Integer pageSize, String status,
            UUID processDefinitionId, UUID topicId, String incidentType,
            Instant createdAfter, Instant createdBefore,
            String sortBy, String sortDir);

    IncidentDetailResponse getById(String environment, UUID id);

    Map<String, Object> retry(String environment, UUID id, RetryIncidentRequest request);

    Map<String, Object> bulkRetry(String environment, BulkRetryIncidentRequest request);

    IncidentDetailResponse resolve(String environment, UUID id, ResolveIncidentRequest request);

    IncidentDetailResponse addComment(String environment, UUID id, String content);

    void deleteComment(String environment, UUID id, UUID commentId);

    void executeBackgroundBulkRetry(
            UUID environmentId, Map<String, Object> filtersMap, List<UUID> scopeTeamIdsList,
            String note);
}