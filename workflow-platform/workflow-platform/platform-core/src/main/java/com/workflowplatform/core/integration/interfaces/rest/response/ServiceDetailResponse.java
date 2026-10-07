package com.workflowplatform.core.integration.interfaces.rest.response;

import java.util.List;

public record ServiceDetailResponse(
        ServiceResponse service,
        List<ServiceCredentialResponse> credentials,
        List<ServiceProcessParticipationResponse> processParticipations,
        List<OrphanServiceTopicPermissionResponse> orphanTopicPermissions,
        List<ServiceHealthCheckResponse> recentHealthChecks
) {}
