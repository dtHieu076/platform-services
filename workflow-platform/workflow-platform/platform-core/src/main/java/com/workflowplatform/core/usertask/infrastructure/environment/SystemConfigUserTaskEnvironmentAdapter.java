package com.workflowplatform.core.usertask.infrastructure.environment;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import java.util.UUID;

public final class SystemConfigUserTaskEnvironmentAdapter implements UserTaskEnvironmentPort {
    private final EnvironmentResolver resolver;

    public SystemConfigUserTaskEnvironmentAdapter(EnvironmentResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public UUID resolve(String environment) {
        return resolver.resolve(environment);
    }
}
