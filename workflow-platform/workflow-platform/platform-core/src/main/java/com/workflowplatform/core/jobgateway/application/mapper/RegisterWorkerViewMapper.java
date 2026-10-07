package com.workflowplatform.core.jobgateway.application.mapper;

import com.workflowplatform.core.jobgateway.application.view.RegisterWorkerView;
import com.workflowplatform.core.jobgateway.domain.model.WorkerRegistration;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;

public final class RegisterWorkerViewMapper {

  public RegisterWorkerView toView(WorkerRegistration registration) {
    return new RegisterWorkerView(
        registration.workerId().value(),
        registration.servicePrincipal().serviceId().value(),
        registration.servicePrincipal().serviceName(),
        registration.topicGrants().stream()
            .filter(WorkerTopicGrant::granted)
            .map(grant -> grant.topicName().value())
            .toList(),
        registration.topicGrants().stream()
            .filter(grant -> !grant.granted())
            .map(
                grant ->
                    new RegisterWorkerView.RejectedTopicView(
                        grant.topicName().value(), grant.reason().name()))
            .toList(),
        registration.registeredAt());
  }
}
