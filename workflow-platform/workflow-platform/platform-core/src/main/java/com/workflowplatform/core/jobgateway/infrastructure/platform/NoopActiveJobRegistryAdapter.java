package com.workflowplatform.core.jobgateway.infrastructure.platform;

import com.workflowplatform.core.jobgateway.application.port.out.ActiveJobRegistryPort;
import java.util.List;

public final class NoopActiveJobRegistryAdapter implements ActiveJobRegistryPort {
    @Override
    public int extendDeadlines(String workerId, List<Long> activeJobKeys) {
        return activeJobKeys == null ? 0 : activeJobKeys.size();
    }
}
