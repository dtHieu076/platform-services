package com.workflowplatform.core.job.infrastructure.environment;

import com.workflowplatform.core.job.application.port.out.JobEnvironmentPort;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import java.util.UUID;

public final class SystemConfigJobEnvironmentAdapter implements JobEnvironmentPort {
    private final EnvironmentResolver resolver;

    public SystemConfigJobEnvironmentAdapter(EnvironmentResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public UUID resolve(String environment) {
        return resolver.resolve(environment);
    }
}
