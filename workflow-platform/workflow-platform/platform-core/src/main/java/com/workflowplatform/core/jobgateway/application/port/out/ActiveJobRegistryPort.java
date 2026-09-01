package com.workflowplatform.core.jobgateway.application.port.out;

import java.util.List;

public interface ActiveJobRegistryPort {
    int extendDeadlines(String workerId, List<Long> activeJobKeys);
}
