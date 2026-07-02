package com.yourplatform.core.incident;

import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.incident.dto.BulkRetryIncidentRequest;
import com.yourplatform.core.incident.dto.IncidentDetailResponse;
import com.yourplatform.core.incident.dto.IncidentListItemResponse;
import com.yourplatform.core.incident.dto.ResolveIncidentRequest;
import com.yourplatform.core.incident.dto.RetryIncidentRequest;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Service contract for Incident use cases (UC-25 -> UC-29).
 * Implementation dispatches UpdateJobRetriesCommand / ResolveIncidentCommand to Zeebe
 * depending on whether the incident is job-linked, per DB spec section 5.
 */
public interface IncidentService {

    // UC-25: list incidents, scoped to caller's teams
    PageResponse<IncidentListItemResponse> list(String environment, Integer page, Integer pageSize, String status,
                                                 UUID processDefinitionId, UUID topicId, String incidentType,
                                                 OffsetDateTime createdAfter, OffsetDateTime createdBefore,
                                                 String sortBy, String sortDir);

    // UC-26: get incident detail including related job and comments
    IncidentDetailResponse getById(String environment, UUID id);

    // UC-27: retry a single incident (two branches: job-linked vs non-job-linked)
    Map<String, Object> retry(String environment, UUID id, RetryIncidentRequest request);

    // UC-28: bulk retry incidents matching a filter (sync for small batches, async job for large ones)
    Map<String, Object> bulkRetry(String environment, BulkRetryIncidentRequest request);

    // UC-29: manually mark an incident as resolved (platform DB only, no Zeebe call)
    IncidentDetailResponse resolve(String environment, UUID id, ResolveIncidentRequest request);
}
