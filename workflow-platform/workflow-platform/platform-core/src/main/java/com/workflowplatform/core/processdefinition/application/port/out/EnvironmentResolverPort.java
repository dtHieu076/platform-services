package com.workflowplatform.core.processdefinition.application.port.out;

public interface EnvironmentResolverPort {
    java.util.UUID resolveEnvironmentId(String environmentCode);
}
