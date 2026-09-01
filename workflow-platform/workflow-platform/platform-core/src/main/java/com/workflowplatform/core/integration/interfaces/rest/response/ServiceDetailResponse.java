package com.workflowplatform.core.integration.interfaces.rest.response;

import java.util.List;

public record ServiceDetailResponse(
        ServiceResponse service,
        List<ServiceCredentialResponse> credentials,
        List<ServiceProcessPermissionResponse> processPermissions,
        List<ServiceTopicPermissionResponse> topicPermissions,
        List<ServiceHealthCheckResponse> recentHealthChecks
) {}
