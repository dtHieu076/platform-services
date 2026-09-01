package com.workflowplatform.core.jobgateway.infrastructure.integration;

import com.workflowplatform.core.jobgateway.application.port.out.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.List;

public final class IntegrationServiceWorkerAuthorizationAdapter implements ServiceWorkerAuthorizationPort {
    @Override
    public List<WorkerTopicGrant> evaluateTopicGrants(ServicePrincipal principal, List<TopicName> requestedTopics) {
        throw new UnsupportedOperationException("Worker topic authorization must be wired to integration through a stable port");
    }
}
