package com.workflowplatform.core.integration.application.view;

import java.util.List;

public record ServiceDetailView(
        ServiceView service,
        List<ServiceCredentialView> credentials,
        List<ServiceProcessParticipationView> processParticipations,
        List<OrphanServiceTopicPermissionView> orphanTopicPermissions,
        List<ServiceHealthCheckView> recentHealthChecks
) {
    public ServiceDetailView {
        credentials = credentials == null ? List.of() : List.copyOf(credentials);
        processParticipations = processParticipations == null ? List.of() : List.copyOf(processParticipations);
        orphanTopicPermissions = orphanTopicPermissions == null ? List.of() : List.copyOf(orphanTopicPermissions);
        recentHealthChecks = recentHealthChecks == null ? List.of() : List.copyOf(recentHealthChecks);
    }
}
