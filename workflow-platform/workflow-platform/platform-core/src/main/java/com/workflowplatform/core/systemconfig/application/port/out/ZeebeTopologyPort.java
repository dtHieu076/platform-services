package com.workflowplatform.core.systemconfig.application.port.out;

public interface ZeebeTopologyPort {
    ConnectionCheckResult check();

    record ConnectionCheckResult(boolean success, String error, long latencyMs) {
    }
}
