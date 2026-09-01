package com.workflowplatform.core.worker.wiring;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.worker.application.port.out.WorkerEnvironmentPort;
import com.workflowplatform.core.worker.infrastructure.environment.SystemConfigWorkerEnvironmentAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerEnvironmentConfig {
    @Bean WorkerEnvironmentPort workerEnvironmentPort(EnvironmentResolver resolver) { return new SystemConfigWorkerEnvironmentAdapter(resolver); }
}
