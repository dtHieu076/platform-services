package com.workflowplatform.core.worker.wiring;

import com.workflowplatform.core.integration.application.port.out.ServiceTopicWorkerCountPort;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.infrastructure.integration.IntegrationServiceTopicWorkerCountAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerIntegrationConfig {
    @Bean
    ServiceTopicWorkerCountPort integrationServiceTopicWorkerCountPort(WorkerRegistryPort registry) {
        return new IntegrationServiceTopicWorkerCountAdapter(registry);
    }
}
