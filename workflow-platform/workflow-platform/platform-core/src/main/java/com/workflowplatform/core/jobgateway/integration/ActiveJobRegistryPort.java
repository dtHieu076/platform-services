package com.workflowplatform.core.jobgateway.integration;

import java.util.List;

public interface ActiveJobRegistryPort {
  int extendDeadlines(String workerId, List<Long> activeJobKeys);
}
