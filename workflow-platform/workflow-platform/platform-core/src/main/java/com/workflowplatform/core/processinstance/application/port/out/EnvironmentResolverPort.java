package com.workflowplatform.core.processinstance.application.port.out;

public interface EnvironmentResolverPort {
    java.util.UUID resolve(String environment);
}
