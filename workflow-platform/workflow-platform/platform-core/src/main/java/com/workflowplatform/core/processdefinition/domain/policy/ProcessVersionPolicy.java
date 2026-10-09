package com.workflowplatform.core.processdefinition.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class ProcessVersionPolicy {
  public void validateVersion(int requestedVersion, int latestVersion) {
    if (requestedVersion < 1 || requestedVersion > latestVersion)
      throw new IllegalArgumentException("INVALID_PROCESS_VERSION");
  }
}
