package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.mapper.*;
import com.workflowplatform.core.jobgateway.domain.policy.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayUseCaseConfig {
    @Bean
    ActivatedJobViewMapper activatedJobViewMapper() {
        return new ActivatedJobViewMapper();
    }

    @Bean
    CompleteJobViewMapper completeJobViewMapper() {
        return new CompleteJobViewMapper();
    }

    @Bean
    FailJobViewMapper failJobViewMapper() {
        return new FailJobViewMapper();
    }

    @Bean
    HeartbeatViewMapper heartbeatViewMapper() {
        return new HeartbeatViewMapper();
    }

    @Bean
    RegisterWorkerViewMapper registerWorkerViewMapper() {
        return new RegisterWorkerViewMapper();
    }

    @Bean
    ThrowBpmnErrorViewMapper throwBpmnErrorViewMapper() {
        return new ThrowBpmnErrorViewMapper();
    }

    @Bean
    FetchJobsViewMapper fetchJobsViewMapper(ActivatedJobViewMapper mapper) {
        return new FetchJobsViewMapper(mapper);
    }

    @Bean
    JobCompletionPolicy jobCompletionPolicy() {
        return new JobCompletionPolicy();
    }

    @Bean
    JobFailurePolicy jobFailurePolicy() {
        return new JobFailurePolicy();
    }

    @Bean
    WorkerAuthorizationPolicy workerAuthorizationPolicy() {
        return new WorkerAuthorizationPolicy();
    }

    @Bean
    WorkerFetchPolicy workerFetchPolicy() {
        return new WorkerFetchPolicy();
    }

    @Bean
    WorkerRegistrationPolicy jobGatewayWorkerRegistrationPolicy() {
        return new WorkerRegistrationPolicy();
    }
}
