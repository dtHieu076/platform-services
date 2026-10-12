package com.workflowplatform.core.identityaccess.authentication.integration;

public interface SsoDiscoveryPort {

  DiscoveryResult testDiscovery(String issuerUrl);

  record DiscoveryResult(boolean success, String message, long latencyMs) {}
}
