package com.workflowplatform.core.systemconfig.domain.policy;

import com.workflowplatform.core.systemconfig.domain.valueobject.EnvironmentName;
import org.springframework.stereotype.Component;

@Component
public final class EnvironmentPolicy {
  public void validateName(String name) {
    new EnvironmentName(name);
  }
}
