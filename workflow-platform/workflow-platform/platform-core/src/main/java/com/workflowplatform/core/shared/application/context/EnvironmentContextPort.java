package com.workflowplatform.core.shared.application.context;

import java.util.Optional;

import com.workflowplatform.core.shared.domain.valueobject.EnvironmentId;

/** Technology-neutral access to the environment bound to the current execution. */
public interface EnvironmentContextPort {
    Optional<EnvironmentId> findCurrentEnvironment();

    default EnvironmentId currentEnvironment(){
        return requireCurrentEnvironment();
    }
    
    default EnvironmentId requireCurrentEnvironment() {
        return findCurrentEnvironment()
            .orElseThrow(() -> new IllegalStateException("ENVIRONMENT_CONTEXT_REQUIRED"));
    }
}
