package com.workflowplatform.core.shared.context;

import com.workflowplatform.core.shared.valueobject.EnvironmentId;
import java.util.Optional;

/** Technology-neutral access to the environment bound to the current execution. */
public interface EnvironmentContextPort {

  Optional<EnvironmentId> findCurrentEnvironment();

  default EnvironmentId currentEnvironment() {
    return requireCurrentEnvironment();
  }

  default EnvironmentId requireCurrentEnvironment() {
    return findCurrentEnvironment()
        .orElseThrow(() -> new IllegalStateException("ENVIRONMENT_CONTEXT_REQUIRED"));
  }
}
