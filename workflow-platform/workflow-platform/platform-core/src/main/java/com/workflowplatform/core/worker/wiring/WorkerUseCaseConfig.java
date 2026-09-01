package com.workflowplatform.core.worker.wiring;

import com.workflowplatform.core.worker.application.mapper.WorkerViewMapper;
import com.workflowplatform.core.worker.application.port.in.GetActiveWorkerUseCase;
import com.workflowplatform.core.worker.application.port.in.RefreshWorkerHeartbeatUseCase;
import com.workflowplatform.core.worker.application.port.in.RegisterWorkerUseCase;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.application.usecase.GetActiveWorkerHandler;
import com.workflowplatform.core.worker.application.usecase.RefreshWorkerHeartbeatHandler;
import com.workflowplatform.core.worker.application.usecase.RegisterWorkerHandler;
import com.workflowplatform.core.worker.domain.policy.WorkerFilterPolicy;
import com.workflowplatform.core.worker.domain.policy.WorkerHeartbeatPolicy;
import com.workflowplatform.core.worker.domain.policy.WorkerRegistrationPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerUseCaseConfig {
    @Bean WorkerViewMapper workerViewMapper() { return new WorkerViewMapper(); }
    @Bean WorkerFilterPolicy workerFilterPolicy() { return new WorkerFilterPolicy(); }
    @Bean WorkerHeartbeatPolicy workerHeartbeatPolicy() { return new WorkerHeartbeatPolicy(); }
    @Bean WorkerRegistrationPolicy workerRegistrationPolicy() { return new WorkerRegistrationPolicy(); }

    @Bean
    RegisterWorkerUseCase workerRegisterWorkerUseCase(
            WorkerRegistryPort registry,
            WorkerRegistrationPolicy policy,
            WorkerViewMapper mapper) {
        return new RegisterWorkerHandler(registry, policy, mapper);
    }

    @Bean
    RefreshWorkerHeartbeatUseCase workerRefreshHeartbeatUseCase(
            WorkerRegistryPort registry,
            WorkerHeartbeatPolicy policy) {
        return new RefreshWorkerHeartbeatHandler(registry, policy);
    }

    @Bean
    GetActiveWorkerUseCase workerGetActiveUseCase(WorkerRegistryPort registry, WorkerViewMapper mapper) {
        return new GetActiveWorkerHandler(registry, mapper);
    }
}
