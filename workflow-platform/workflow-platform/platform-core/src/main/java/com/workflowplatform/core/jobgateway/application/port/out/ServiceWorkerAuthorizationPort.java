package com.workflowplatform.core.jobgateway.application.port.out;

import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.List;

public interface ServiceWorkerAuthorizationPort {
    List<WorkerTopicGrant> evaluateTopicGrants(ServicePrincipal principal, List<TopicName> requestedTopics);
}
