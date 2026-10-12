package com.workflowplatform.core.systemconfig.integration;

public interface ZeebeTopologyPort {

  ConnectionCheckResult check();

  record ConnectionCheckResult(boolean success, String error, long latencyMs) {}
}
