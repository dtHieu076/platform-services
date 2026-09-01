package com.workflowplatform.core.integration.application.view;

import java.util.List;

public record ServiceDetailView(
        ServiceView service,
        List<ServiceCredentialView> credentials,
        List<ServiceProcessPermissionView> processPermissions,
        List<ServiceTopicPermissionView> topicPermissions,
        List<ServiceHealthCheckView> recentHealthChecks) {
    public ServiceDetailView {
        credentials = credentials == null ? List.of() : List.copyOf(credentials);
        processPermissions = processPermissions == null ? List.of() : List.copyOf(processPermissions);
        topicPermissions = topicPermissions == null ? List.of() : List.copyOf(topicPermissions);
        recentHealthChecks = recentHealthChecks == null ? List.of() : List.copyOf(recentHealthChecks);
    }
}
