package com.workflowplatform.core.integration.dto.response;

import java.util.List;

public record ServiceDetailResponse(
    ServiceResponse service,
    List<ServiceCredentialResponse> credentials,
    List<ServiceProcessParticipationResponse> processParticipations,
    List<OrphanServiceTopicPermissionResponse> orphanTopicPermissions,
    List<ServiceHealthCheckResponse> recentHealthChecks,
    long inFlightJobCount,
    long failedJobCount24h) {

  public ServiceDetailResponse {
    credentials = credentials == null ? List.of() : List.copyOf(credentials);
    processParticipations =
        processParticipations == null ? List.of() : List.copyOf(processParticipations);
    orphanTopicPermissions =
        orphanTopicPermissions == null ? List.of() : List.copyOf(orphanTopicPermissions);
    recentHealthChecks = recentHealthChecks == null ? List.of() : List.copyOf(recentHealthChecks);
  }
}
