package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.mapper.*;
import com.workflowplatform.core.jobgateway.application.port.in.*;
import com.workflowplatform.core.jobgateway.application.port.out.*;
import com.workflowplatform.core.jobgateway.application.usecase.*;
import com.workflowplatform.core.jobgateway.domain.policy.*;
import com.workflowplatform.core.jobgateway.infrastructure.transaction.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayTransactionConfig {
  @Bean
  RegisterWorkerUseCase registerWorkerUseCase(
      ServiceCredentialAuthenticationPort authentication,
      ServiceWorkerAuthorizationPort authorization,
      WorkerLifecyclePort workers,
      RateLimitPort rateLimit,
      WorkerRegistrationPolicy registrationPolicy,
      WorkerAuthorizationPolicy authorizationPolicy,
      RegisterWorkerViewMapper mapper,
      WorkerTimePort time) {
    return new TransactionalRegisterWorkerUseCase(
        new RegisterWorkerHandler(
            authentication,
            authorization,
            workers,
            rateLimit,
            registrationPolicy,
            authorizationPolicy,
            mapper,
            time));
  }

  @Bean
  FetchJobsUseCase fetchJobsUseCase(
      ServiceCredentialAuthenticationPort authentication,
      ServiceWorkerAuthorizationPort authorization,
      WorkerLifecyclePort workers,
      JobCommandPort jobs,
      RateLimitPort rateLimit,
      WorkerAuthorizationPolicy authorizationPolicy,
      WorkerFetchPolicy fetchPolicy,
      FetchJobsViewMapper mapper) {
    return new TransactionalFetchJobsUseCase(
        new FetchJobsHandler(
            authentication,
            authorization,
            workers,
            jobs,
            rateLimit,
            authorizationPolicy,
            fetchPolicy,
            mapper));
  }

  @Bean
  CompleteJobUseCase completeJobUseCase(
      ServiceCredentialAuthenticationPort authentication,
      JobCommandPort jobs,
      RateLimitPort rateLimit,
      JobCompletionPolicy policy,
      CompleteJobViewMapper mapper) {
    return new TransactionalCompleteJobUseCase(
        new CompleteJobHandler(authentication, jobs, rateLimit, policy, mapper));
  }

  @Bean
  FailJobUseCase failJobUseCase(
      ServiceCredentialAuthenticationPort authentication,
      JobCommandPort jobs,
      RateLimitPort rateLimit,
      JobFailurePolicy policy,
      FailJobViewMapper mapper) {
    return new TransactionalFailJobUseCase(
        new FailJobHandler(authentication, jobs, rateLimit, policy, mapper));
  }

  @Bean
  ThrowBpmnErrorUseCase throwBpmnErrorUseCase(
      ServiceCredentialAuthenticationPort authentication,
      JobCommandPort jobs,
      RateLimitPort rateLimit,
      ThrowBpmnErrorViewMapper mapper) {
    return new TransactionalThrowBpmnErrorUseCase(
        new ThrowBpmnErrorHandler(authentication, jobs, rateLimit, mapper));
  }

  @Bean
  HeartbeatUseCase heartbeatUseCase(
      ServiceCredentialAuthenticationPort authentication,
      WorkerLifecyclePort workers,
      ActiveJobRegistryPort activeJobs,
      RateLimitPort rateLimit,
      WorkerTimePort time,
      HeartbeatViewMapper mapper) {
    return new TransactionalHeartbeatUseCase(
        new HeartbeatHandler(authentication, workers, activeJobs, rateLimit, time, mapper));
  }
}
