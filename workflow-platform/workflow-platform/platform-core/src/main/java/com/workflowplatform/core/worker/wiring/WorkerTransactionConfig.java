package com.workflowplatform.core.worker.wiring;

import com.workflowplatform.core.worker.application.mapper.WorkerViewMapper;
import com.workflowplatform.core.worker.application.port.in.ListWorkersUseCase;
import com.workflowplatform.core.worker.application.port.out.WorkerEnvironmentPort;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.application.usecase.ListWorkersHandler;
import com.workflowplatform.core.worker.domain.policy.WorkerFilterPolicy;
import com.workflowplatform.core.worker.infrastructure.transaction.TransactionalListWorkersUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerTransactionConfig {
    @Bean
    ListWorkersUseCase listWorkersUseCase(
            WorkerEnvironmentPort environments,
            WorkerRegistryPort registry,
            WorkerFilterPolicy filterPolicy,
            WorkerViewMapper mapper) {
        return new TransactionalListWorkersUseCase(new ListWorkersHandler(environments, registry, filterPolicy, mapper));
    }
}
