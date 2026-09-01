package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.port.out.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.infrastructure.worker.WorkerLifecycleAdapter;
import com.workflowplatform.core.worker.application.port.in.GetActiveWorkerUseCase;
import com.workflowplatform.core.worker.application.port.in.RefreshWorkerHeartbeatUseCase;
import com.workflowplatform.core.worker.application.port.in.RegisterWorkerUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayWorkerConfig {
    @Bean
    WorkerLifecyclePort jobGatewayWorkerLifecyclePort(
            RegisterWorkerUseCase register,
            RefreshWorkerHeartbeatUseCase heartbeat,
            GetActiveWorkerUseCase getActive) {
        return new WorkerLifecycleAdapter(register, heartbeat, getActive);
    }
}
