package com.workflowplatform.core.incident.service;

import com.workflowplatform.core.incident.dto.request.ListIncidentsRequest;
import com.workflowplatform.core.incident.dto.request.LookupIncidentsRequest;
import com.workflowplatform.core.incident.dto.response.IncidentDetailResponse;
import com.workflowplatform.core.incident.dto.response.IncidentLookupResponse;
import com.workflowplatform.core.incident.dto.response.IncidentPageResponse;
import java.util.List;
import java.util.UUID;

public interface IncidentQueryService {

  IncidentPageResponse list(UUID environmentId, ListIncidentsRequest request);

  IncidentDetailResponse detail(UUID environmentId, UUID incidentId);

  List<IncidentLookupResponse> lookup(UUID environmentId, LookupIncidentsRequest request);

  /** Đếm số incident khớp filter — dùng cho bulk retry. Internal — không expose qua controller. */
  int countMatching(UUID environmentId, ListIncidentsRequest request);
}
