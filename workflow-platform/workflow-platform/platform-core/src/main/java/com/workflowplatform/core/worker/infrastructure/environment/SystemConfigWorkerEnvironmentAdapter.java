package com.workflowplatform.core.worker.infrastructure.environment;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.worker.application.port.out.WorkerEnvironmentPort;
import java.util.UUID;

public final class SystemConfigWorkerEnvironmentAdapter implements WorkerEnvironmentPort {
    private final EnvironmentResolver resolver;

    public SystemConfigWorkerEnvironmentAdapter(EnvironmentResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public UUID resolve(String environment) {
        return resolver.resolve(environment);
    }
}
