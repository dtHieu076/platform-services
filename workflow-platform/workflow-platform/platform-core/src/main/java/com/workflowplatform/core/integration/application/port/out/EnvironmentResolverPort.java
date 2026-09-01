package com.workflowplatform.core.integration.application.port.out;

import java.util.UUID;

public interface EnvironmentResolverPort {
    UUID resolve(String environment);
}
