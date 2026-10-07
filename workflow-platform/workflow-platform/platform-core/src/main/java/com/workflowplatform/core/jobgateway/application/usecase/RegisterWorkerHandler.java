package com.workflowplatform.core.jobgateway.application.usecase;

import com.workflowplatform.core.jobgateway.application.command.RegisterWorkerCommand;
import com.workflowplatform.core.jobgateway.application.mapper.RegisterWorkerViewMapper;
import com.workflowplatform.core.jobgateway.application.port.in.RegisterWorkerUseCase;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerTimePort;
import com.workflowplatform.core.jobgateway.application.view.RegisterWorkerView;
import com.workflowplatform.core.jobgateway.domain.model.WorkerRegistration;
import com.workflowplatform.core.jobgateway.domain.policy.WorkerAuthorizationPolicy;
import com.workflowplatform.core.jobgateway.domain.policy.WorkerRegistrationPolicy;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.domain.valueobject.WorkerId;

public final class RegisterWorkerHandler implements RegisterWorkerUseCase {
  private final ServiceCredentialAuthenticationPort authentication;
  private final ServiceWorkerAuthorizationPort authorization;
  private final WorkerLifecyclePort workers;
  private final RateLimitPort rateLimit;
  private final WorkerRegistrationPolicy registrationPolicy;
  private final WorkerAuthorizationPolicy authorizationPolicy;
  private final RegisterWorkerViewMapper mapper;
  private final WorkerTimePort time;

  public RegisterWorkerHandler(
      ServiceCredentialAuthenticationPort authentication,
      ServiceWorkerAuthorizationPort authorization,
      WorkerLifecyclePort workers,
      RateLimitPort rateLimit,
      WorkerRegistrationPolicy registrationPolicy,
      WorkerAuthorizationPolicy authorizationPolicy,
      RegisterWorkerViewMapper mapper,
      WorkerTimePort time) {
    this.authentication = authentication;
    this.authorization = authorization;
    this.workers = workers;
    this.rateLimit = rateLimit;
    this.registrationPolicy = registrationPolicy;
    this.authorizationPolicy = authorizationPolicy;
    this.mapper = mapper;
    this.time = time;
  }

  @Override
  public RegisterWorkerView execute(RegisterWorkerCommand command) {
    var principal = authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());
    rateLimit.check(principal, "worker.register");
    var topics = command.topicNames().stream().map(TopicName::of).toList();
    registrationPolicy.validateTopics(topics);
    var grants = authorization.evaluateTopicGrants(principal, topics);
    authorizationPolicy.requireAtLeastOneGrantedTopic(grants);
    var registration =
        new WorkerRegistration(
            WorkerId.of(command.workerId()),
            principal,
            grants,
            MaxJobs.of(command.maxJobs()),
            JobTimeout.of(command.jobTimeoutMs()),
            command.metadata(),
            time.now());
    workers.register(registration);
    return mapper.toView(registration);
  }
}
