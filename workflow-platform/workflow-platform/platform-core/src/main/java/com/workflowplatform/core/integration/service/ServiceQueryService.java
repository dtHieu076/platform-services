package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.request.ListRecentFailuresRequest;
import com.workflowplatform.core.integration.dto.request.ListServicesRequest;
import com.workflowplatform.core.integration.dto.request.LookupServicesRequest;
import com.workflowplatform.core.integration.dto.response.RecentFailureItemResponse;
import com.workflowplatform.core.integration.dto.response.ServiceAvailabilityResponse;
import com.workflowplatform.core.integration.dto.response.ServiceDetailResponse;
import com.workflowplatform.core.integration.dto.response.ServiceHealthCheckResponse;
import com.workflowplatform.core.integration.dto.response.ServiceLiveStatsResponse;
import com.workflowplatform.core.integration.dto.response.ServiceLookupResponse;
import com.workflowplatform.core.integration.dto.response.ServicePageResponse;
import java.util.List;
import java.util.UUID;

public interface ServiceQueryService {

  ServicePageResponse list(UUID environmentId, ListServicesRequest request);

  ServiceDetailResponse detail(UUID environmentId, UUID serviceId);

  List<ServiceLookupResponse> lookup(UUID environmentId, LookupServicesRequest request);

  ServiceAvailabilityResponse checkAvailability(UUID environmentId, String serviceId);

  List<ServiceHealthCheckResponse> listHealthChecks(UUID environmentId, UUID serviceId, int limit);

  List<RecentFailureItemResponse> recentFailures(
      UUID environmentId, UUID serviceId, ListRecentFailuresRequest request);

  ServiceLiveStatsResponse liveStats(UUID environmentId, UUID serviceId);
}
