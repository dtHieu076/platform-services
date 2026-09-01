package com.workflowplatform.core.systemconfig.infrastructure.zeebe;

import com.workflowplatform.core.systemconfig.application.port.out.ZeebeTopologyPort;

public final class ZeebeTopologyAdapter implements ZeebeTopologyPort {
    @Override
    public ConnectionCheckResult check() {
        return new ConnectionCheckResult(true, null, 0L);
    }
}
